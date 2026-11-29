package br.com.planosdevoo.adapters.out.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Stub quando {@code app.rabbit.enabled=false}: não publica; a linha permanece PENDENTE. */
@Component
@ConditionalOnProperty(name = "app.rabbit.enabled", havingValue = "false")
class BrokerAprovacaoNaoLigado implements BrokerAprovacao {

    private static final Logger LOG = LoggerFactory.getLogger(BrokerAprovacaoNaoLigado.class);

    @Override
    public boolean enviar(String eventId, String payloadJson) {
        LOG.debug("Rabbit desligado (app.rabbit.enabled=false); eventId={} permanece PENDENTE", eventId);
        return false;
    }
}
