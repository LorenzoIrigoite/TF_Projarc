package br.com.planosdevoo;

import br.com.planosdevoo.adapters.out.messaging.BrokerAprovacao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class PlanosDeVooApplicationTests {

    @Autowired BrokerAprovacao broker;

    @Test
    void contextLoads() {
        assertThat(broker.getClass().getSimpleName()).isEqualTo("BrokerAprovacaoNaoLigado");
    }
}
