package br.com.planosdevoo.application;

import br.com.planosdevoo.domain.validacao.ResultadoValidacao;

/** Aprovação recusada porque o plano viola regras (HTTP 422); nenhuma reserva é efetivada. */
public class PlanoReprovadoException extends RuntimeException {

    private final transient ResultadoValidacao resultado;

    public PlanoReprovadoException(long planoId, ResultadoValidacao resultado) {
        super("Plano " + planoId + " não pode ser aprovado: " + resultado.violacoes().size() + " violação(ões)");
        this.resultado = resultado;
    }

    public ResultadoValidacao resultado() {
        return resultado;
    }
}
