package br.com.planosdevoo.adapters.out.messaging;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.connection.CorrelationData.Confirm;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;

@ExtendWith(MockitoExtension.class)
class BrokerAprovacaoRabbitTest {

    @Mock RabbitTemplate rabbit;
    BrokerAprovacaoRabbit broker;

    @BeforeEach
    void ligar() {
        broker = new BrokerAprovacaoRabbit(rabbit);
    }

    @Test
    void confirmAckDevolveTrue() {
        simularConfirm(new Confirm(true, null));
        assertThat(broker.enviar("evt-1", "{\"planoId\":1}")).isTrue();
    }

    @Test
    void confirmNackDevolveFalse() {
        simularConfirm(new Confirm(false, "nack"));
        assertThat(broker.enviar("evt-2", "{}")).isFalse();
    }

    private void simularConfirm(Confirm confirm) {
        doAnswer(inv -> {
            CorrelationData dados = inv.getArgument(4);
            dados.getFuture().complete(confirm);
            return null;
        }).when(rabbit).convertAndSend(
                eq(RabbitAprovacaoConfig.EXCHANGE),
                eq(RabbitAprovacaoConfig.ROUTING_KEY),
                any(),
                any(MessagePostProcessor.class),
                any(CorrelationData.class));
    }
}
