package br.com.planosdevoo.application.service;

import br.com.planosdevoo.application.PlanoReprovadoException;
import br.com.planosdevoo.application.RecursoNaoEncontradoException;
import br.com.planosdevoo.domain.DadosInvalidosException;
import br.com.planosdevoo.domain.OperacaoNaoPermitidaException;
import br.com.planosdevoo.domain.plano.SituacaoPlano;
import br.com.planosdevoo.domain.reserva.ReservasPlano;
import br.com.planosdevoo.domain.validacao.Violacao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = "app.relogio.instante-fixo=2026-11-01T00:00:00")
@ActiveProfiles("test")
class PlanoDeVooServiceIntegracaoTest {

    @Autowired PlanoDeVooService servico;
    @Autowired DisponibilidadeService disponibilidade;

    private static LocalDateTime fev(int dia, int h, int m) {
        return LocalDateTime.of(2027, 2, dia, h, m);
    }

    /** POA ──R1 (sobrevoo FLN)──> FLN ──R4──> CWB, PR-PAS (800 km/h). */
    private long planoPoaCwb(LocalDateTime partida, int altitude, int vagaCwb) {
        long id = servico.criar(new NovoPlano(1L, "PR-PAS", "POA", "CWB", partida)).plano().id();
        servico.definirPercurso(id, List.of(
                new DadosTrecho("R1", altitude, partida, false, null, null),
                new DadosTrecho("R4", altitude, partida.plusMinutes(28), true, vagaCwb, 60)));
        return id;
    }

    @Test
    void cicloCompletoDeCriacaoValidacaoEAprovacao() {
        long id = planoPoaCwb(fev(1, 12, 0), 30000, 2);

        ResultadoValidacaoPlano validacao = servico.validar(id);
        assertThat(validacao.resultado().violacoes()).isEmpty();
        assertThat(servico.reservas(id).vazio()).as("validar não reserva").isTrue();
        assertThat(servico.buscar(id).plano().situacao()).isEqualTo(SituacaoPlano.EM_EDICAO);

        PlanoDetalhado aprovado = servico.aprovar(id);
        assertThat(aprovado.plano().situacao()).isEqualTo(SituacaoPlano.APROVADO);
        ReservasPlano reservas = servico.reservas(id);
        assertThat(reservas.altitudes()).hasSize(2);
        assertThat(reservas.vagas()).hasSize(2);
        assertThat(servico.listar(Optional.of(SituacaoPlano.APROVADO))).extracting(p -> p.plano().id()).contains(id);
    }

    @Test
    void aprovacaoReprovadaNaoReservaEPlanoContinuaEmEdicao() {
        long id = servico.criar(new NovoPlano(2L, "PT-CUR", "POA", "FLN", fev(2, 12, 0))).plano().id();
        servico.adicionarTrecho(id, new DadosTrecho("R1", 25000, fev(2, 12, 0), true, 1, 30));

        assertThatThrownBy(() -> servico.aprovar(id))
                .isInstanceOfSatisfying(PlanoReprovadoException.class, e ->
                        assertThat(e.resultado().violacoes()).extracting(Violacao::codigo).containsExactly("AUTONOMIA_EXCEDIDA"));
        assertThat(servico.buscar(id).plano().situacao()).isEqualTo(SituacaoPlano.EM_EDICAO);
        assertThat(servico.reservas(id).vazio()).isTrue();
    }

    @Test
    void aprovacaoConsideraADisponibilidadeNoMomentoDaOperacao() {
        long a = planoPoaCwb(fev(3, 12, 0), 31000, 3);
        long b = planoPoaCwb(fev(3, 12, 0), 31000, 4);
        assertThat(servico.validar(a).resultado().valido()).isTrue();
        assertThat(servico.validar(b).resultado().valido()).as("em edição nada é reservado").isTrue();

        servico.aprovar(a);

        assertThat(servico.validar(b).resultado().violacoes()).extracting(Violacao::codigo)
                .containsOnly("ALTITUDE_INDISPONIVEL");
        assertThatThrownBy(() -> servico.aprovar(b)).isInstanceOf(PlanoReprovadoException.class);
        assertThat(servico.reservas(b).vazio()).isTrue();
    }

    @Test
    void cancelamentoDePlanoFuturoLiberaAsReservas() {
        long id = planoPoaCwb(fev(4, 12, 0), 32000, 5);
        servico.aprovar(id);
        assertThat(disponibilidade.altitudes("R1", fev(4, 12, 0), fev(4, 13, 0)).altitudesLivres())
                .extracting("pes").doesNotContain(32000);

        PlanoDetalhado cancelado = servico.cancelar(id);

        assertThat(cancelado.plano().situacao()).isEqualTo(SituacaoPlano.CANCELADO);
        assertThat(servico.reservas(id).vazio()).isTrue();
        assertThat(disponibilidade.altitudes("R1", fev(4, 12, 0), fev(4, 13, 0)).altitudesLivres())
                .extracting("pes").contains(32000);
        assertThat(servico.buscar(id).plano().trechos()).as("preserva as informações").hasSize(2);
        assertThatThrownBy(() -> servico.cancelar(id)).isInstanceOf(OperacaoNaoPermitidaException.class);
    }

    @Test
    void planoAprovadoComPartidaJaOcorridaNaoPodeSerCancelado() {
        long id = planoPoaCwb(LocalDateTime.of(2026, 10, 10, 12, 0), 30000, 6);
        servico.aprovar(id);

        assertThatThrownBy(() -> servico.cancelar(id)).isInstanceOf(OperacaoNaoPermitidaException.class);
        assertThat(servico.buscar(id).plano().situacao()).isEqualTo(SituacaoPlano.APROVADO);
        assertThat(servico.reservas(id).vazio()).isFalse();
    }

    @Test
    void planoAbandonadoNaoPodeMaisSerAlteradoValidadoOuAprovado() {
        long id = planoPoaCwb(fev(5, 12, 0), 30000, 7);

        assertThat(servico.abandonar(id).plano().situacao()).isEqualTo(SituacaoPlano.ABANDONADO);

        assertThatThrownBy(() -> servico.adicionarTrecho(id, new DadosTrecho("R1", 30000, fev(5, 12, 0), false, null, null)))
                .isInstanceOf(OperacaoNaoPermitidaException.class);
        assertThatThrownBy(() -> servico.validar(id)).isInstanceOf(OperacaoNaoPermitidaException.class);
        assertThatThrownBy(() -> servico.aprovar(id)).isInstanceOf(OperacaoNaoPermitidaException.class);
        assertThat(servico.listar(Optional.of(SituacaoPlano.ABANDONADO))).extracting(p -> p.plano().id()).contains(id);
    }

    @Test
    void planoAprovadoNaoPodeSerModificado() {
        long id = planoPoaCwb(fev(6, 12, 0), 33000, 8);
        servico.aprovar(id);

        assertThatThrownBy(() -> servico.removerTrecho(id, 1)).isInstanceOf(OperacaoNaoPermitidaException.class);
        assertThatThrownBy(() -> servico.alterarDados(id, new NovoPlano(1L, "PR-PAS", "POA", "CWB", fev(6, 13, 0))))
                .isInstanceOf(OperacaoNaoPermitidaException.class);
        assertThatThrownBy(() -> servico.aprovar(id)).isInstanceOf(OperacaoNaoPermitidaException.class);
    }

    @Test
    void edicaoDePlanoAprovadoExigeEstadoAntesDeValidarAerovia() {
        long id = planoPoaCwb(fev(7, 12, 0), 33000, 8);
        servico.aprovar(id);
        DadosTrecho inexistente = new DadosTrecho("R404", 33000, fev(7, 12, 0), false, null, null);

        assertThatThrownBy(() -> servico.definirPercurso(id, List.of(inexistente)))
                .isInstanceOf(OperacaoNaoPermitidaException.class);
        assertThatThrownBy(() -> servico.adicionarTrecho(id, inexistente))
                .isInstanceOf(OperacaoNaoPermitidaException.class);
        assertThatThrownBy(() -> servico.substituirTrecho(id, 1, inexistente))
                .isInstanceOf(OperacaoNaoPermitidaException.class);
    }

    @Test
    void referenciasInexistentesSaoRejeitadas() {
        assertThatThrownBy(() -> servico.criar(new NovoPlano(999L, "PR-PAS", "POA", "CWB", fev(7, 12, 0))))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> servico.criar(new NovoPlano(1L, "XX-XXX", "POA", "CWB", fev(7, 12, 0))))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> servico.criar(new NovoPlano(1L, "PR-PAS", "POA", "ZZZ", fev(7, 12, 0))))
                .isInstanceOf(RecursoNaoEncontradoException.class);

        long id = servico.criar(new NovoPlano(1L, "PR-PAS", "POA", "CWB", fev(7, 12, 0))).plano().id();
        assertThatThrownBy(() -> servico.adicionarTrecho(id, new DadosTrecho("R404", 30000, fev(7, 12, 0), false, null, null)))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> servico.adicionarTrecho(id, new DadosTrecho("R1", 30000, fev(7, 12, 0), true, null, 30)))
                .isInstanceOf(DadosInvalidosException.class);
        assertThatThrownBy(() -> servico.buscar(424242L)).isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void edicaoProgressivaDoPercursoRecalculaOsHorarios() {
        long id = servico.criar(new NovoPlano(1L, "PR-PAS", "POA", "CWB", fev(8, 12, 0))).plano().id();
        servico.adicionarTrecho(id, new DadosTrecho("R1", 30000, fev(8, 12, 0), false, null, null));
        servico.adicionarTrecho(id, new DadosTrecho("R4", 30000, fev(8, 12, 30), true, 9, 60));
        assertThat(servico.validar(id).resultado().violacoes()).extracting(Violacao::codigo)
                .containsExactly("HORARIO_INCOMPATIVEL");

        PlanoDetalhado corrigido = servico.substituirTrecho(id, 2, new DadosTrecho("R4", 30000, fev(8, 12, 28), true, 9, 60));
        assertThat(corrigido.trajetoria().trechos().get(1).chegadaCalculada()).isEqualTo(fev(8, 12, 47));
        assertThat(servico.validar(id).resultado().valido()).isTrue();
    }
}
