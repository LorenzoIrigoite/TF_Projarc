package br.com.planosdevoo.application.service;

import br.com.planosdevoo.application.PlanoReprovadoException;
import br.com.planosdevoo.application.port.out.AprovacaoEfetivada;
import br.com.planosdevoo.application.port.out.AprovacaoPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@SpringBootTest(properties = "app.relogio.instante-fixo=2026-11-01T00:00:00")
@ActiveProfiles("test")
class PlanoDeVooServiceAprovacaoPublisherTest {

    @Autowired PlanoDeVooService servico;
    @MockitoBean AprovacaoPublisher publisher;

    @BeforeEach
    void limparPublisher() {
        reset(publisher);
    }

    private static LocalDateTime fev(int dia, int h, int m) {
        return LocalDateTime.of(2027, 2, dia, h, m);
    }

    private long planoPoaCwb(LocalDateTime partida, int altitude, int vagaCwb) {
        long id = servico.criar(new NovoPlano(1L, "PR-PAS", "POA", "CWB", partida)).plano().id();
        servico.definirPercurso(id, List.of(
                new DadosTrecho("R1", altitude, partida, false, null, null),
                new DadosTrecho("R4", altitude, partida.plusMinutes(28), true, vagaCwb, 60)));
        return id;
    }

    @Test
    void publicarUmaVezAposAprovacaoBemSucedidaENuncaNaValidacao() {
        long id = planoPoaCwb(fev(20, 12, 0), 30000, 2);

        servico.validar(id);
        verifyNoInteractions(publisher);

        PlanoDetalhado aprovado = servico.aprovar(id);
        ArgumentCaptor<AprovacaoEfetivada> capturado = ArgumentCaptor.forClass(AprovacaoEfetivada.class);
        verify(publisher, times(1)).publicar(capturado.capture());

        AprovacaoEfetivada mensagem = capturado.getValue();
        assertThat(aprovado.plano().id()).isEqualTo(id);
        assertThat(mensagem.planoId()).isEqualTo(id);
        assertThat(mensagem.contractVersion()).isEqualTo(AprovacaoEfetivada.VERSAO_CONTRATO);
        assertThat(mensagem.criadorId()).isEqualTo(mensagem.pilotoId()).isEqualTo(1L);
        assertThat(mensagem.pilotoNome()).isNotBlank();
        assertThat(UUID.fromString(mensagem.eventId())).isNotNull();
        assertThat(mensagem.aprovadoEm()).isEqualTo(LocalDateTime.of(2026, 11, 1, 0, 0));
        assertThat(mensagem.origem()).isEqualTo("POA");
        assertThat(mensagem.destino()).isEqualTo("CWB");
        assertThat(mensagem.aeronave().prefixo()).isEqualTo("PR-PAS");
        assertThat(mensagem.trechos()).hasSize(2);
        assertThat(mensagem.sobrevoos()).hasSize(1);
        assertThat(mensagem.pousos()).hasSize(1);
        assertThat(mensagem.vagas()).extracting(AprovacaoEfetivada.VagaAprovada::numeroVaga).containsExactly(2);
        assertThat(mensagem.permanencias()).hasSize(1);
    }

    @Test
    void naoPublicaQuandoAprovacaoFalha() {
        long id = servico.criar(new NovoPlano(2L, "PT-CUR", "POA", "FLN", fev(21, 12, 0))).plano().id();
        servico.adicionarTrecho(id, new DadosTrecho("R1", 25000, fev(21, 12, 0), true, 1, 30));

        assertThatThrownBy(() -> servico.aprovar(id)).isInstanceOf(PlanoReprovadoException.class);
        verifyNoInteractions(publisher);
    }
}
