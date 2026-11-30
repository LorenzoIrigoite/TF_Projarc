package br.com.planosdevoo.adapters.out.messaging;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/** Monta os beans de produção do RabbitMQ (sem broker: a conexão só abre no primeiro envio). */
@SpringBootTest(properties = {"app.rabbit.enabled=true", "spring.autoconfigure.exclude="})
@ActiveProfiles("test")
class RabbitHabilitadoContextoTest {

    @Autowired BrokerAprovacao broker;

    @Test
    void usaOBrokerRabbitQuandoHabilitado() {
        assertThat(broker).isInstanceOf(BrokerAprovacaoRabbit.class);
    }
}
