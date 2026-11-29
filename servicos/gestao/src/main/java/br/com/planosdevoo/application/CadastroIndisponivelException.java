package br.com.planosdevoo.application;

/** Cadastro da malha aérea inacessível ou com falha (HTTP 503). Não confundir com 404 de recurso. */
public class CadastroIndisponivelException extends RuntimeException {

    public CadastroIndisponivelException(String mensagem) {
        super(mensagem);
    }

    public CadastroIndisponivelException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
