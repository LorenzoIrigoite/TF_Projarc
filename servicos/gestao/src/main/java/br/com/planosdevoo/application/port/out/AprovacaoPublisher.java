package br.com.planosdevoo.application.port.out;

/** Publica uma aprovação efetivada. Implementação atual: insert no outbox (mesma TX). */
public interface AprovacaoPublisher {

    void publicar(AprovacaoEfetivada aprovacao);
}
