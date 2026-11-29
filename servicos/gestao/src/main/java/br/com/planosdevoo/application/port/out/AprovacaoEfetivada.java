package br.com.planosdevoo.application.port.out;

import br.com.planosdevoo.domain.frota.Aeronave;
import br.com.planosdevoo.domain.frota.AeronaveComercialCarga;
import br.com.planosdevoo.domain.frota.AeronaveComercialPassageiros;
import br.com.planosdevoo.domain.frota.AeronaveParticular;
import br.com.planosdevoo.domain.frota.CategoriaAeronave;
import br.com.planosdevoo.domain.frota.Piloto;
import br.com.planosdevoo.domain.plano.PlanoDeVoo;
import br.com.planosdevoo.domain.plano.Pouso;
import br.com.planosdevoo.domain.trajetoria.Trajetoria;
import br.com.planosdevoo.domain.trajetoria.TrechoCalculado;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * Snapshot da aprovação efetivada para publicação posterior (contrato §6.4).
 * Não contém tipos de infraestrutura (Rabbit, outbox, HTTP).
 */
public record AprovacaoEfetivada(
        String eventId,
        long planoId,
        LocalDateTime aprovadoEm,
        String contractVersion,
        long criadorId,
        long pilotoId,
        String pilotoNome,
        AeronaveAprovada aeronave,
        String origem,
        String destino,
        LocalDateTime partidaPrevista,
        List<TrechoAprovado> trechos,
        List<PousoAprovado> pousos,
        List<SobrevooAprovado> sobrevoos,
        List<VagaAprovada> vagas,
        List<PermanenciaAprovada> permanencias
) {

    public static final String VERSAO_CONTRATO = "1";

    /** Prefixo estável do eventId nas aprovações da carga inicial (spec §8.1). */
    public static final String PREFIXO_EVENTO_CARGA = "carga-inicial-aprovacao-";

    public static String eventIdCargaInicial(long planoId) {
        return PREFIXO_EVENTO_CARGA + planoId;
    }

    public AprovacaoEfetivada {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(aprovadoEm, "aprovadoEm");
        Objects.requireNonNull(contractVersion, "contractVersion");
        Objects.requireNonNull(pilotoNome, "pilotoNome");
        Objects.requireNonNull(aeronave, "aeronave");
        Objects.requireNonNull(origem, "origem");
        Objects.requireNonNull(destino, "destino");
        Objects.requireNonNull(partidaPrevista, "partidaPrevista");
        trechos = List.copyOf(trechos);
        pousos = List.copyOf(pousos);
        sobrevoos = List.copyOf(sobrevoos);
        vagas = List.copyOf(vagas);
        permanencias = List.copyOf(permanencias);
    }

    public static AprovacaoEfetivada de(String eventId, LocalDateTime aprovadoEm, PlanoDeVoo plano,
                                       Trajetoria trajetoria, Piloto piloto, Aeronave aeronave) {
        List<TrechoCalculado> calculados = trajetoria.trechos();
        List<TrechoAprovado> trechos = calculados.stream().map(TrechoAprovado::de).toList();
        List<PousoAprovado> pousos = calculados.stream().filter(TrechoCalculado::pouso).map(PousoAprovado::de).toList();
        List<SobrevooAprovado> sobrevoos = calculados.stream()
                .filter(t -> !t.pouso())
                .map(t -> new SobrevooAprovado(t.aerovia().destino(), t.ordem()))
                .toList();
        List<VagaAprovada> vagas = pousos.stream()
                .map(p -> new VagaAprovada(p.aeroporto(), p.numeroVaga()))
                .toList();
        List<PermanenciaAprovada> permanencias = pousos.stream()
                .map(p -> new PermanenciaAprovada(p.aeroporto(), p.inicio(), p.fim()))
                .toList();
        long pilotoId = plano.pilotoId();
        return new AprovacaoEfetivada(
                eventId,
                plano.id(),
                aprovadoEm,
                VERSAO_CONTRATO,
                pilotoId,
                pilotoId,
                piloto.nome(),
                AeronaveAprovada.de(aeronave),
                plano.origem(),
                plano.destino(),
                plano.partidaPrevista(),
                trechos,
                pousos,
                sobrevoos,
                vagas,
                permanencias
        );
    }

    public record AeronaveAprovada(String prefixo, CategoriaAeronave categoria, int velocidadeCruzeiroKmh,
                                   int autonomiaKm, String empresaManutencao, String companhiaAerea,
                                   Integer capacidadePassageiros, Integer capacidadeToneladas) {

        static AeronaveAprovada de(Aeronave a) {
            String empresa = a instanceof AeronaveParticular p ? p.empresaManutencao() : null;
            String companhia = switch (a) {
                case AeronaveComercialPassageiros p -> p.companhiaAerea();
                case AeronaveComercialCarga c -> c.companhiaAerea();
                default -> null;
            };
            Integer passageiros = a instanceof AeronaveComercialPassageiros p ? p.capacidadePassageiros() : null;
            Integer toneladas = a instanceof AeronaveComercialCarga c ? c.capacidadeToneladas() : null;
            return new AeronaveAprovada(a.prefixo(), a.categoria(), a.velocidadeCruzeiroKmh(), a.autonomiaKm(),
                    empresa, companhia, passageiros, toneladas);
        }
    }

    public record TrechoAprovado(int ordem, String aeroviaId, String origem, String destino, int altitudePes,
                                 LocalDateTime entradaPrevista, LocalDateTime chegadaCalculada, String tipoPassagem,
                                 Integer numeroVaga, Integer permanenciaMinutos) {

        static TrechoAprovado de(TrechoCalculado t) {
            Pouso pouso = t.trecho().passagem() instanceof Pouso p ? p : null;
            return new TrechoAprovado(t.ordem(), t.aerovia().id(), t.aerovia().origem(), t.aerovia().destino(),
                    t.trecho().altitude().pes(), t.trecho().entradaPrevista(), t.chegadaCalculada(),
                    pouso != null ? "POUSO" : "SOBREVOO",
                    pouso != null ? pouso.numeroVaga() : null,
                    pouso != null ? pouso.permanenciaMinutos() : null);
        }
    }

    public record PousoAprovado(int ordem, String aeroporto, int numeroVaga, int permanenciaMinutos,
                                LocalDateTime inicio, LocalDateTime fim) {

        static PousoAprovado de(TrechoCalculado t) {
            Pouso pouso = (Pouso) t.trecho().passagem();
            var intervalo = t.permanencia().orElseThrow();
            return new PousoAprovado(t.ordem(), t.aerovia().destino(), pouso.numeroVaga(), pouso.permanenciaMinutos(),
                    intervalo.inicio(), intervalo.fim());
        }
    }

    public record SobrevooAprovado(String aeroporto, int ordemTrecho) {
    }

    public record VagaAprovada(String aeroporto, int numeroVaga) {
    }

    public record PermanenciaAprovada(String aeroporto, LocalDateTime inicio, LocalDateTime fim) {
    }
}
