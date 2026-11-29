package br.com.planosdevoo.domain.plano;

import br.com.planosdevoo.domain.Altitude;
import br.com.planosdevoo.domain.DadosInvalidosException;
import br.com.planosdevoo.domain.OperacaoNaoPermitidaException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlanoDeVooTest {

    private static final LocalDateTime PARTIDA = LocalDateTime.of(2026, 12, 1, 8, 0);
    private static final Trecho R1 = new Trecho("R1", new Altitude(30000), PARTIDA, new Sobrevoo());
    private static final Trecho R4 = new Trecho("R4", new Altitude(30000), PARTIDA.plusMinutes(28), new Pouso(2, 60));

    private static PlanoDeVoo novoPlano() {
        return PlanoDeVoo.novo(1L, "PR-PAS", "POA", "CWB", PARTIDA);
    }

    @Test
    void planoNasceEmEdicaoSemTrechos() {
        PlanoDeVoo plano = novoPlano();
        assertThat(plano.situacao()).isEqualTo(SituacaoPlano.EM_EDICAO);
        assertThat(plano.trechos()).isEmpty();
        assertThat(plano.id()).isNull();
    }

    @Test
    void percursoPodeSerConstruidoProgressivamente() {
        PlanoDeVoo plano = novoPlano();
        plano.adicionarTrecho(R1);
        plano.adicionarTrecho(R4);
        plano.removerTrecho(1);
        assertThat(plano.trechos()).containsExactly(R4);
        plano.substituirTrecho(1, R1);
        assertThat(plano.trechos()).containsExactly(R1);
    }

    @Test
    void ordemDeTrechoInexistenteEhRejeitada() {
        PlanoDeVoo plano = novoPlano();
        plano.definirPercurso(java.util.List.of(R1, R4));
        assertThatThrownBy(() -> plano.substituirTrecho(3, R1)).isInstanceOf(DadosInvalidosException.class);
        assertThatThrownBy(() -> plano.removerTrecho(0)).isInstanceOf(DadosInvalidosException.class);
    }

    @Test
    void planoAprovadoNaoPodeSerModificadoNemAprovadoNovamente() {
        PlanoDeVoo plano = novoPlano();
        plano.aprovar();
        assertThat(plano.situacao()).isEqualTo(SituacaoPlano.APROVADO);
        assertThatThrownBy(() -> plano.adicionarTrecho(R1)).isInstanceOf(OperacaoNaoPermitidaException.class);
        assertThatThrownBy(() -> plano.alterarDados(2L, "PR-PAX", "POA", "FLN", PARTIDA))
                .isInstanceOf(OperacaoNaoPermitidaException.class);
        assertThatThrownBy(plano::aprovar).isInstanceOf(OperacaoNaoPermitidaException.class);
        assertThatThrownBy(plano::abandonar).isInstanceOf(OperacaoNaoPermitidaException.class);
    }

    @Test
    void planoEmEdicaoPodeSerAbandonadoEDepoisNaoMudaMais() {
        PlanoDeVoo plano = novoPlano();
        plano.abandonar();
        assertThat(plano.situacao()).isEqualTo(SituacaoPlano.ABANDONADO);
        assertThatThrownBy(() -> plano.definirPercurso(java.util.List.of(R1))).isInstanceOf(OperacaoNaoPermitidaException.class);
        assertThatThrownBy(plano::aprovar).isInstanceOf(OperacaoNaoPermitidaException.class);
    }

    @Test
    void cancelamentoSomenteDePlanoAprovadoComPartidaFutura() {
        PlanoDeVoo emEdicao = novoPlano();
        assertThatThrownBy(() -> emEdicao.cancelar(PARTIDA.minusDays(1))).isInstanceOf(OperacaoNaoPermitidaException.class);

        PlanoDeVoo jaPartiu = novoPlano();
        jaPartiu.aprovar();
        assertThatThrownBy(() -> jaPartiu.cancelar(PARTIDA)).isInstanceOf(OperacaoNaoPermitidaException.class);
        assertThat(jaPartiu.situacao()).isEqualTo(SituacaoPlano.APROVADO);

        PlanoDeVoo futuro = novoPlano();
        futuro.aprovar();
        futuro.cancelar(PARTIDA.minusHours(9));
        assertThat(futuro.situacao()).isEqualTo(SituacaoPlano.CANCELADO);
        assertThatThrownBy(() -> futuro.cancelar(PARTIDA.minusHours(9))).isInstanceOf(OperacaoNaoPermitidaException.class);
    }

    @Test
    void alterarDadosEmEdicao() {
        PlanoDeVoo plano = novoPlano();
        plano.alterarDados(2L, "PR-PAX", "POA", "FLN", PARTIDA.plusHours(1));
        assertThat(plano.pilotoId()).isEqualTo(2L);
        assertThat(plano.prefixoAeronave()).isEqualTo("PR-PAX");
        assertThat(plano.destino()).isEqualTo("FLN");
        assertThat(plano.partidaPrevista()).isEqualTo(PARTIDA.plusHours(1));
    }

    @Test
    void trechosExpostosNaoSaoModificaveis() {
        PlanoDeVoo plano = novoPlano();
        plano.adicionarTrecho(R1);
        assertThatThrownBy(() -> plano.trechos().add(R4)).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void pousoExigeVagaEPermanenciaPositivas() {
        assertThatThrownBy(() -> new Pouso(0, 10)).isInstanceOf(DadosInvalidosException.class);
        assertThatThrownBy(() -> new Pouso(1, 0)).isInstanceOf(DadosInvalidosException.class);
    }
}
