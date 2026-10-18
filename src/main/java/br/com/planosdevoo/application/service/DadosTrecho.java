package br.com.planosdevoo.application.service;

import br.com.planosdevoo.domain.Altitude;
import br.com.planosdevoo.domain.DadosInvalidosException;
import br.com.planosdevoo.domain.plano.Pouso;
import br.com.planosdevoo.domain.plano.Sobrevoo;
import br.com.planosdevoo.domain.plano.Trecho;

import java.time.LocalDateTime;

/**
 * Trecho informado pelo usuário.
 *
 * @param pouso              true = pouso (exige vaga e permanência); false = sobrevoo
 * @param numeroVaga         vaga pretendida (somente pouso)
 * @param permanenciaMinutos tempo de permanência em minutos (somente pouso)
 */
public record DadosTrecho(String aeroviaId, int altitude, LocalDateTime entrada, boolean pouso,
                          Integer numeroVaga, Integer permanenciaMinutos) {

    public Trecho paraTrecho() {
        if (pouso && (numeroVaga == null || permanenciaMinutos == null)) {
            throw new DadosInvalidosException("Pouso exige vaga pretendida e tempo de permanência");
        }
        return new Trecho(aeroviaId, new Altitude(altitude), entrada,
                pouso ? new Pouso(numeroVaga, permanenciaMinutos) : new Sobrevoo());
    }
}
