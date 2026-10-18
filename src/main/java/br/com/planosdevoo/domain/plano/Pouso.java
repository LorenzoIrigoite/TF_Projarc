package br.com.planosdevoo.domain.plano;

import br.com.planosdevoo.domain.DadosInvalidosException;

/**
 * Pouso com permanência: ocupa a vaga pretendida durante a permanência e reabastece a aeronave.
 * Indicar a vaga não constitui reserva.
 */
public record Pouso(int numeroVaga, int permanenciaMinutos) implements Passagem {

    public Pouso {
        if (numeroVaga < 1) {
            throw new DadosInvalidosException("Número da vaga deve ser positivo");
        }
        if (permanenciaMinutos < 1) {
            throw new DadosInvalidosException("Tempo de permanência deve ser de ao menos 1 minuto");
        }
    }
}
