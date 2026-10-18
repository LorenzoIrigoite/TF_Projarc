package br.com.planosdevoo.domain.plano;

import java.util.Set;

/**
 * Ciclo de vida do plano: EM_EDICAO → APROVADO | ABANDONADO; APROVADO → CANCELADO.
 * Cancelado e abandonado são finais.
 */
public enum SituacaoPlano {
    EM_EDICAO,
    APROVADO,
    CANCELADO,
    ABANDONADO;

    public boolean podeIrPara(SituacaoPlano destino) {
        return switch (this) {
            case EM_EDICAO -> Set.of(APROVADO, ABANDONADO).contains(destino);
            case APROVADO -> destino == CANCELADO;
            case CANCELADO, ABANDONADO -> false;
        };
    }
}
