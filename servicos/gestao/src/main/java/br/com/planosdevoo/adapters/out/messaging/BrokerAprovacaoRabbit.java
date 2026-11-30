package br.com.planosdevoo.adapters.out.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.connection.CorrelationData.Confirm;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
@ConditionalOnProperty(name = "app.rabbit.enabled", havingValue = "true", matchIfMissing = true)
class BrokerAprovacaoRabbit implements BrokerAprovacao {

    private static final Logger LOG = LoggerFactory.getLogger(BrokerAprovacaoRabbit.class);
    private static final long CONFIRMA_SEGUNDOS = 5;

    private final RabbitTemplate rabbit;
    private final AmqpAdmin topologia;

    BrokerAprovacaoRabbit(RabbitTemplate rabbit, AmqpAdmin topologia) {
        this.rabbit = rabbit;
        this.topologia = topologia;
    }

    @Override
    public boolean enviar(String eventId, String payloadJson) {
        CorrelationData confirmacao = new CorrelationData(eventId);
        rabbit.convertAndSend(
                RabbitAprovacaoConfig.EXCHANGE,
                RabbitAprovacaoConfig.ROUTING_KEY,
                payloadJson,
                mensagem -> {
                    mensagem.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                    mensagem.getMessageProperties().setContentType(MessageProperties.CONTENT_TYPE_JSON);
                    mensagem.getMessageProperties().setMessageId(eventId);
                    return mensagem;
                },
                confirmacao);
        try {
            Confirm confirm = confirmacao.getFuture().get(CONFIRMA_SEGUNDOS, TimeUnit.SECONDS);
            if (confirm == null || !confirm.isAck()) {
                LOG.warn("Broker recusou aprovação eventId={}: {}", eventId,
                        confirm == null ? "sem confirm" : confirm.getReason());
                return false;
            }
            if (confirmacao.getReturned() != null) {
                // mandatory=true: o broker aceitou, mas nenhuma fila recebeu (ex.: fila apagada).
                // Não conta como publicada; redeclara a topologia para a próxima rodada do worker.
                LOG.warn("Aprovação eventId={} sem fila de destino ({}); topologia redeclarada, permanece PENDENTE",
                        eventId, confirmacao.getReturned().getReplyText());
                if (topologia instanceof RabbitAdmin admin) {
                    admin.initialize();
                }
                return false;
            }
            return true;
        } catch (TimeoutException e) {
            LOG.warn("Timeout aguardando confirm do broker eventId={}", eventId);
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrompido ao publicar aprovação " + eventId, e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("Falha ao publicar aprovação " + eventId, e.getCause());
        }
    }
}
