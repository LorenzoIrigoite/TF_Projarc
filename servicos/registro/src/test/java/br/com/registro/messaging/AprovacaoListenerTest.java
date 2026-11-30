package br.com.registro.messaging;

import br.com.registro.service.MensagemInvalidaException;
import br.com.registro.service.RegistroAprovacaoService;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.dao.DataAccessResourceFailureException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;

class AprovacaoListenerTest {

    private final RegistroAprovacaoService registro = mock(RegistroAprovacaoService.class);
    private final AprovacaoListener listener = new AprovacaoListener(registro);

    @Test
    void payloadInvalidoERejeitadoSemRequeue() {
        doThrow(new MensagemInvalidaException("JSON inválido")).when(registro).registrar("{");

        assertThatThrownBy(() -> listener.consumir("{"))
                .isInstanceOf(AmqpRejectAndDontRequeueException.class);
    }

    @Test
    void falhaDeBancoPropagaParaVoltarAFila() {
        doThrow(new DataAccessResourceFailureException("banco fora")).when(registro).registrar("{}");

        assertThatThrownBy(() -> listener.consumir("{}"))
                .isInstanceOf(DataAccessResourceFailureException.class);
    }
}
