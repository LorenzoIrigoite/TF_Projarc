package br.com.registro.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name = "app.rabbit.enabled", havingValue = "true", matchIfMissing = true)
public class RabbitAprovacaoConfig {

    public static final String EXCHANGE = "aprovacoes.exchange";
    public static final String QUEUE = "aprovacoes";
    public static final String ROUTING_KEY = "aprovacao.efetivada";
    public static final String DLX = "aprovacoes.dlx";
    public static final String DLQ = "aprovacoes.dlq";

    @Bean
    TopicExchange aprovacoesExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    /**
     * Mensagens rejeitadas sem requeue (payload inválido) vão para {@code aprovacoes.dlq}.
     * Gestão e registro declaram a fila com os mesmos argumentos (senão o broker recusa a declaração).
     */
    @Bean
    Queue aprovacoesQueue() {
        return QueueBuilder.durable(QUEUE).deadLetterExchange(DLX).deadLetterRoutingKey(DLQ).build();
    }

    @Bean
    DirectExchange aprovacoesDeadLetterExchange() {
        return new DirectExchange(DLX, true, false);
    }

    @Bean
    Queue aprovacoesDeadLetterQueue() {
        return QueueBuilder.durable(DLQ).build();
    }

    @Bean
    Binding aprovacoesDeadLetterBinding(Queue aprovacoesDeadLetterQueue, DirectExchange aprovacoesDeadLetterExchange) {
        return BindingBuilder.bind(aprovacoesDeadLetterQueue).to(aprovacoesDeadLetterExchange).with(DLQ);
    }

    @Bean
    Binding aprovacoesBinding(Queue aprovacoesQueue, TopicExchange aprovacoesExchange) {
        return BindingBuilder.bind(aprovacoesQueue).to(aprovacoesExchange).with(ROUTING_KEY);
    }
}
