package br.com.registro.messaging;

import br.com.registro.config.RabbitAprovacaoConfig;
import br.com.registro.service.RegistroAprovacaoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * ACK automático só depois do método retornar (gravação no banco concluída).
 * Qualquer exceção impede o ACK; a mensagem volta à fila.
 */
@Component
@ConditionalOnProperty(name = "app.rabbit.enabled", havingValue = "true", matchIfMissing = true)
public class AprovacaoListener {

    private static final Logger LOG = LoggerFactory.getLogger(AprovacaoListener.class);

    private final RegistroAprovacaoService registro;

    public AprovacaoListener(RegistroAprovacaoService registro) {
        this.registro = registro;
    }

    @RabbitListener(queues = RabbitAprovacaoConfig.QUEUE)
    public void consumir(String payloadJson) {
        LOG.debug("Mensagem recebida na fila {}", RabbitAprovacaoConfig.QUEUE);
        registro.registrar(payloadJson);
    }
}
