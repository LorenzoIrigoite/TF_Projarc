package br.com.planosdevoo.domain.rede;

import br.com.planosdevoo.domain.DadosInvalidosException;

/**
 * Ligação aérea orientada entre dois aeroportos. Imutável: depois de cadastrada não pode ser
 * alterada nem excluída, preservando planos e reservas que a referenciam.
 */
public record Aerovia(String id, String origem, String destino, int distanciaKm) {

    public Aerovia {
        if (id == null || id.isBlank()) {
            throw new DadosInvalidosException("Identificador da aerovia é obrigatório");
        }
        if (origem == null || destino == null) {
            throw new DadosInvalidosException("Origem e destino da aerovia são obrigatórios");
        }
        if (origem.equals(destino)) {
            throw new DadosInvalidosException("Aerovia deve ligar aeroportos distintos");
        }
        if (distanciaKm <= 0) {
            throw new DadosInvalidosException("Distância da aerovia deve ser positiva");
        }
    }

    /** Tempo de voo à velocidade de cruzeiro, arredondado para cima ao minuto. */
    public int duracaoMinutos(int velocidadeKmh) {
        return Math.ceilDiv(distanciaKm * 60, velocidadeKmh);
    }
}
