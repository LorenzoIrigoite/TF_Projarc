package br.com.planosdevoo.adapters.out.messaging;

/**
 * Envio da mensagem de outbox ao broker.
 * Produção: {@code BrokerAprovacaoRabbit}. Testes: {@code BrokerAprovacaoNaoLigado}.
 */
public interface BrokerAprovacao {

    /** @return {@code true} se o broker aceitou a mensagem (worker marca PUBLICADO) */
    boolean enviar(String eventId, String payloadJson);
}
