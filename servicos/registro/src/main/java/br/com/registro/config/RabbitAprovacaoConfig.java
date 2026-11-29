package br.com.registro.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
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

    @Bean
    TopicExchange aprovacoesExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    Queue aprovacoesQueue() {
        return QueueBuilder.durable(QUEUE).build();
    }

    @Bean
    Binding aprovacoesBinding(Queue aprovacoesQueue, TopicExchange aprovacoesExchange) {
        return BindingBuilder.bind(aprovacoesQueue).to(aprovacoesExchange).with(ROUTING_KEY);
    }
}
