package br.com.planosdevoo.adapters.in.carga;

import br.com.planosdevoo.application.CadastroIndisponivelException;
import br.com.planosdevoo.application.service.PlanoDeVooService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.Clock;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CargaInicialTentativasTest {

    private final PlanoDeVooService servico = mock(PlanoDeVooService.class);
    private final PlatformTransactionManager transacoes = mock(PlatformTransactionManager.class);

    private CargaInicialPlanos carga(int tentativas) {
        return new CargaInicialPlanos(servico, Clock.systemDefaultZone(), transacoes, tentativas, Duration.ZERO);
    }

    @Test
    void cadastroIndisponivelNaSubidaRepeteACargaAteConseguir() throws Exception {
        when(servico.existeAlgum())
                .thenThrow(new CadastroIndisponivelException("fora"))
                .thenReturn(true);

        carga(3).run(new DefaultApplicationArguments());

        verify(servico, times(2)).existeAlgum();
    }

    @Test
    void desisteDepoisDoLimiteDeTentativas() {
        when(servico.existeAlgum()).thenThrow(new CadastroIndisponivelException("fora"));

        assertThatThrownBy(() -> carga(2).run(new DefaultApplicationArguments()))
                .isInstanceOf(CadastroIndisponivelException.class);
        verify(servico, times(2)).existeAlgum();
    }
}
