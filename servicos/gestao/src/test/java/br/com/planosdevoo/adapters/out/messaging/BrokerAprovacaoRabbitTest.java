package br.com.planosdevoo.adapters.out.messaging;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.ReturnedMessage;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.connection.CorrelationData.Confirm;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class BrokerAprovacaoRabbitTest {

    @Mock RabbitTemplate rabbit;
    @Mock RabbitAdmin topologia;
    BrokerAprovacaoRabbit broker;

    @BeforeEach
    void ligar() {
        broker = new BrokerAprovacaoRabbit(rabbit, topologia);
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

    @Test
    void mensagemSemFilaDeDestinoNaoContaComoPublicada() {
        ReturnedMessage devolvida = new ReturnedMessage(new Message(new byte[0], new MessageProperties()),
                312, "NO_ROUTE", RabbitAprovacaoConfig.EXCHANGE, RabbitAprovacaoConfig.ROUTING_KEY);
        simularConfirm(new Confirm(true, null), devolvida);

        assertThat(broker.enviar("evt-3", "{}")).isFalse();
        verify(topologia).initialize();
    }

    private void simularConfirm(Confirm confirm) {
        simularConfirm(confirm, null);
    }

    private void simularConfirm(Confirm confirm, ReturnedMessage devolvida) {
        doAnswer(inv -> {
            CorrelationData dados = inv.getArgument(4);
            dados.setReturned(devolvida);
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
