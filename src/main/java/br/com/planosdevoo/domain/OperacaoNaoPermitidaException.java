package br.com.planosdevoo.domain;

/** Operação incompatível com o estado atual (ex.: alterar um plano aprovado). */
public class OperacaoNaoPermitidaException extends RuntimeException {

    public OperacaoNaoPermitidaException(String mensagem) {
        super(mensagem);
    }
}
