package br.com.planosdevoo.application;

/** Recurso reservado concorrentemente por outra aprovação; a transação é desfeita (HTTP 409). */
public class ConflitoReservaException extends RuntimeException {

    public ConflitoReservaException(String mensagem) {
        super(mensagem);
    }
}
