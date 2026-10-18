package br.com.planosdevoo.domain.trajetoria;

import br.com.planosdevoo.domain.DadosInvalidosException;
import br.com.planosdevoo.domain.frota.Aeronave;
import br.com.planosdevoo.domain.plano.PlanoDeVoo;
import br.com.planosdevoo.domain.plano.Pouso;
import br.com.planosdevoo.domain.plano.Trecho;
import br.com.planosdevoo.domain.rede.Aerovia;
import br.com.planosdevoo.domain.reserva.ReservaAltitude;
import br.com.planosdevoo.domain.reserva.ReservaVaga;
import br.com.planosdevoo.domain.reserva.ReservasPlano;
import br.com.planosdevoo.domain.tempo.Intervalo;
import br.com.planosdevoo.domain.tempo.Slot;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Horários calculados de um plano: duração = distância / velocidade de cruzeiro e
 * chegada = entrada + duração, para cada trecho. É sempre recalculada a partir de dados imutáveis
 * (aerovias e aeronaves não são alteradas), portanto é estável para planos finalizados.
 */
public final class Trajetoria {

    private final List<TrechoCalculado> trechos;

    private Trajetoria(List<TrechoCalculado> trechos) {
        this.trechos = List.copyOf(trechos);
    }

    public static Trajetoria calcular(PlanoDeVoo plano, Aeronave aeronave, Map<String, Aerovia> aerovias) {
        List<TrechoCalculado> calculados = new ArrayList<>();
        LocalDateTime entradaEsperada = plano.partidaPrevista();
        int ordem = 1;
        for (Trecho trecho : plano.trechos()) {
            Aerovia aerovia = aerovias.get(trecho.aeroviaId());
            if (aerovia == null) {
                throw new DadosInvalidosException("Aerovia " + trecho.aeroviaId() + " inexistente");
            }
            int duracao = aerovia.duracaoMinutos(aeronave.velocidadeCruzeiroKmh());
            LocalDateTime chegada = trecho.entradaPrevista().plusMinutes(duracao);
            Optional<Intervalo> permanencia = trecho.passagem() instanceof Pouso pouso
                    ? Optional.of(new Intervalo(chegada, chegada.plusMinutes(pouso.permanenciaMinutos())))
                    : Optional.empty();
            TrechoCalculado calculado = new TrechoCalculado(ordem++, trecho, aerovia, duracao, entradaEsperada, chegada,
                    new Intervalo(trecho.entradaPrevista(), chegada), permanencia);
            calculados.add(calculado);
            entradaEsperada = calculado.saida();
        }
        return new Trajetoria(calculados);
    }

    public List<TrechoCalculado> trechos() {
        return trechos;
    }

    /** Chegada calculada ao destino final (antes da permanência). */
    public Optional<LocalDateTime> chegadaFinal() {
        return trechos.isEmpty() ? Optional.empty() : Optional.of(trechos.getLast().chegadaCalculada());
    }

    /** Uma reserva por slot de cada aerovia utilizada e de cada vaga ocupada nos pousos. */
    public ReservasPlano reservasNecessarias(long planoId) {
        List<ReservaAltitude> altitudes = new ArrayList<>();
        List<ReservaVaga> vagas = new ArrayList<>();
        for (TrechoCalculado t : trechos) {
            for (Slot slot : Slot.cobrindo(t.usoAerovia())) {
                altitudes.add(new ReservaAltitude(planoId, t.aerovia().id(), t.trecho().altitude(), slot));
            }
            if (t.trecho().passagem() instanceof Pouso pouso) {
                for (Slot slot : Slot.cobrindo(t.permanencia().orElseThrow())) {
                    vagas.add(new ReservaVaga(planoId, t.aerovia().destino(), pouso.numeroVaga(), slot));
                }
            }
        }
        return new ReservasPlano(altitudes, vagas);
    }
}
