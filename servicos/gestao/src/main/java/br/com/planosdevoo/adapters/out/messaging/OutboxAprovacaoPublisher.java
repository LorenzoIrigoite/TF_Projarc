package br.com.planosdevoo.adapters.out.messaging;

import br.com.planosdevoo.adapters.out.persistence.entity.OutboxAprovacaoEntity;
import br.com.planosdevoo.adapters.out.persistence.jpa.OutboxAprovacaoJpaRepository;
import br.com.planosdevoo.application.port.out.AprovacaoEfetivada;
import br.com.planosdevoo.application.port.out.AprovacaoPublisher;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * Grava a aprovação no outbox na mesma transação do {@code aprovar}.
 * O envio ao broker fica no {@link OutboxAprovacaoWorker} (fora desta transação).
 */
@Component
class OutboxAprovacaoPublisher implements AprovacaoPublisher {

    private final OutboxAprovacaoJpaRepository outbox;
    private final ObjectMapper json;
    private final Clock relogio;

    OutboxAprovacaoPublisher(OutboxAprovacaoJpaRepository outbox, ObjectMapper json, Clock relogio) {
        this.outbox = outbox;
        this.json = json;
        this.relogio = relogio;
    }

    @Override
    @Transactional
    public void publicar(AprovacaoEfetivada aprovacao) {
        outbox.save(new OutboxAprovacaoEntity(aprovacao.eventId(), serializar(aprovacao),
                LocalDateTime.now(relogio)));
    }

    private String serializar(AprovacaoEfetivada aprovacao) {
        try {
            return json.writeValueAsString(aprovacao);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Falha ao serializar aprovação para o outbox", e);
        }
    }
}
