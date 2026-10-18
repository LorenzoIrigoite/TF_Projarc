package br.com.planosdevoo.domain.trajetoria;

import br.com.planosdevoo.domain.plano.Trecho;
import br.com.planosdevoo.domain.rede.Aerovia;
import br.com.planosdevoo.domain.tempo.Intervalo;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Trecho com os horários determinados pelo sistema.
 *
 * @param entradaEsperada entrada que o percurso exige (partida, chegada anterior ou chegada + permanência)
 * @param usoAerovia      [entrada prevista, chegada calculada)
 * @param permanencia     [chegada, chegada + permanência) quando há pouso
 */
public record TrechoCalculado(int ordem, Trecho trecho, Aerovia aerovia, int duracaoMinutos,
                              LocalDateTime entradaEsperada, LocalDateTime chegadaCalculada,
                              Intervalo usoAerovia, Optional<Intervalo> permanencia) {

    public LocalDateTime saida() {
        return permanencia.map(Intervalo::fim).orElse(chegadaCalculada);
    }

    public boolean pouso() {
        return permanencia.isPresent();
    }
}
