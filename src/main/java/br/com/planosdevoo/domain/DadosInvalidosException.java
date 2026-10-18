package br.com.planosdevoo.domain;

/** Valor que viola uma invariante do domínio (ex.: altitude fora da faixa, intervalo vazio). */
public class DadosInvalidosException extends RuntimeException {

    public DadosInvalidosException(String mensagem) {
        super(mensagem);
    }
}
