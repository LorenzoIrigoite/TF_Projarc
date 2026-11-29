package br.com.planosdevoo.adapters.in.carga;

import br.com.planosdevoo.adapters.out.persistence.jpa.OutboxAprovacaoJpaRepository;
import br.com.planosdevoo.application.port.out.AprovacaoEfetivada;
import br.com.planosdevoo.application.service.PlanoDeVooService;
import br.com.planosdevoo.application.service.PlanoDetalhado;
import br.com.planosdevoo.domain.plano.SituacaoPlano;
import br.com.planosdevoo.domain.reserva.ReservaAltitude;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {"app.carga-inicial.habilitada=true", "app.relogio.instante-fixo=2026-11-01T00:00:00"})
@ActiveProfiles("test")
class CargaInicialIntegracaoTest {

    private static final LocalDate DATA_REFERENCIA = LocalDate.of(2026, 12, 1);

    @Autowired PlanoDeVooService servico;
    @Autowired CargaInicialPlanos carga;
    @Autowired OutboxAprovacaoJpaRepository outbox;

    private List<PlanoDetalhado> planos(SituacaoPlano situacao) {
        return servico.listar(Optional.of(situacao));
    }

    @Test
    void cargaCriaPlanosEmTodasAsSituacoes() {
        assertThat(servico.listar(Optional.empty())).hasSize(10);
        assertThat(planos(SituacaoPlano.APROVADO)).hasSize(7);
        assertThat(planos(SituacaoPlano.EM_EDICAO)).hasSize(1);
        assertThat(planos(SituacaoPlano.ABANDONADO)).hasSize(1);
        assertThat(planos(SituacaoPlano.CANCELADO)).hasSize(1);
    }

    @Test
    void reservasDosPlanosAprovadosOcupamAoMenos60PorCentoDasAeroviasNaDataDeReferencia() {
        Set<String> aeroviasOcupadas = planos(SituacaoPlano.APROVADO).stream()
                .flatMap(p -> servico.reservas(p.plano().id()).altitudes().stream())
                .filter(r -> r.slot().inicio().toLocalDate().equals(DATA_REFERENCIA))
                .map(ReservaAltitude::aeroviaId)
                .collect(Collectors.toSet());
        assertThat(aeroviasOcupadas).hasSizeGreaterThanOrEqualTo(5)
                .containsExactlyInAnyOrder("R1", "R2", "R3", "R4", "R5", "R6", "R7", "R8");
    }

    @Test
    void planoCanceladoNaoMantemReservasEPlanoEmEdicaoEhValido() {
        long cancelado = planos(SituacaoPlano.CANCELADO).getFirst().plano().id();
        assertThat(servico.reservas(cancelado).vazio()).isTrue();

        long emEdicao = planos(SituacaoPlano.EM_EDICAO).getFirst().plano().id();
        assertThat(servico.validar(emEdicao).resultado().violacoes()).isEmpty();
    }

    @Test
    void haUmPlanoAprovadoJaExecutadoAntesDaDataDeReferencia() {
        assertThat(planos(SituacaoPlano.APROVADO))
                .anyMatch(p -> p.plano().partidaPrevista().toLocalDate().equals(LocalDate.of(2026, 10, 10)));
    }

    @Test
    void cargaNaoSeRepeteQuandoJaExistemPlanos() throws Exception {
        carga.run(new DefaultApplicationArguments());
        assertThat(servico.listar(Optional.empty())).hasSize(10);
    }

    @Test
    void aprovacoesDaCargaUsamEventIdEstavelNoOutbox() {
        List<Long> idsAprovados = servico.listar(Optional.empty()).stream()
                .filter(p -> p.plano().situacao() == SituacaoPlano.APROVADO
                        || p.plano().situacao() == SituacaoPlano.CANCELADO)
                .map(p -> p.plano().id())
                .toList();
        assertThat(idsAprovados).hasSize(8);
        for (long id : idsAprovados) {
            String eventId = AprovacaoEfetivada.eventIdCargaInicial(id);
            assertThat(outbox.findByEventId(eventId)).isPresent()
                    .get()
                    .satisfies(linha -> {
                        assertThat(linha.getStatus().name()).isEqualTo("PENDENTE");
                        assertThat(linha.getPayloadJson()).contains("\"planoId\":" + id);
                    });
        }
    }
}
