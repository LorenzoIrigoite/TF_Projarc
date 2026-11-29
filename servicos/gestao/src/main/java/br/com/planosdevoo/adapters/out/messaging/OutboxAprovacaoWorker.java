package br.com.planosdevoo.adapters.out.messaging;

import br.com.planosdevoo.adapters.out.persistence.entity.OutboxAprovacaoEntity;
import br.com.planosdevoo.adapters.out.persistence.entity.OutboxAprovacaoEntity.Status;
import br.com.planosdevoo.adapters.out.persistence.jpa.OutboxAprovacaoJpaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Relê linhas PENDENTE e tenta o {@link BrokerAprovacao}.
 * Aceite do broker marca PUBLICADO; falha de envio permanece PENDENTE (com ultimoErro) para retentativa.
 */
@Component
@EnableScheduling
@ConditionalOnProperty(name = "app.outbox.worker.enabled", havingValue = "true", matchIfMissing = true)
class OutboxAprovacaoWorker {

    private static final Logger LOG = LoggerFactory.getLogger(OutboxAprovacaoWorker.class);

    private final OutboxAprovacaoJpaRepository outbox;
    private final BrokerAprovacao broker;
    private final Clock relogio;

    OutboxAprovacaoWorker(OutboxAprovacaoJpaRepository outbox, BrokerAprovacao broker, Clock relogio) {
        this.outbox = outbox;
        this.broker = broker;
        this.relogio = relogio;
    }

    @Scheduled(fixedDelayString = "${app.outbox.poll-ms:5000}")
    @Transactional
    public void processarPendentes() {
        List<OutboxAprovacaoEntity> pendentes = outbox.findByStatusOrderByCriadoEmAsc(Status.PENDENTE);
        if (pendentes.isEmpty()) {
            return;
        }
        LOG.debug("Outbox de aprovação: {} linha(s) PENDENTE", pendentes.size());
        LocalDateTime agora = LocalDateTime.now(relogio);
        for (OutboxAprovacaoEntity linha : pendentes) {
            try {
                if (broker.enviar(linha.getEventId(), linha.getPayloadJson())) {
                    linha.marcarPublicado(agora);
                }
            } catch (RuntimeException e) {
                linha.registrarFalhaTemporaria(e.getMessage());
                LOG.warn("Falha ao publicar outbox eventId={} (permanece PENDENTE): {}",
                        linha.getEventId(), e.getMessage());
            }
        }
    }
}
