package br.com.planosdevoo.adapters.out.messaging;

import br.com.planosdevoo.adapters.out.persistence.entity.OutboxAprovacaoEntity;
import br.com.planosdevoo.adapters.out.persistence.entity.OutboxAprovacaoEntity.Status;
import br.com.planosdevoo.adapters.out.persistence.jpa.OutboxAprovacaoJpaRepository;
import br.com.planosdevoo.application.PlanoReprovadoException;
import br.com.planosdevoo.application.port.out.AprovacaoEfetivada;
import br.com.planosdevoo.application.service.DadosTrecho;
import br.com.planosdevoo.application.service.NovoPlano;
import br.com.planosdevoo.application.service.PlanoDeVooService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = "app.relogio.instante-fixo=2026-11-01T00:00:00")
@ActiveProfiles("test")
class OutboxAprovacaoIntegracaoTest {

    @Autowired PlanoDeVooService servico;
    @Autowired OutboxAprovacaoJpaRepository outbox;
    @Autowired ObjectMapper json;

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

    private List<OutboxAprovacaoEntity> doPlano(long planoId) {
        return outbox.findAll().stream()
                .filter(e -> e.getPayloadJson().contains("\"planoId\":" + planoId))
                .toList();
    }

    @Test
    void aprovarInsereOutboxPendenteNaMesmaTransacao() throws Exception {
        long id = planoPoaCwb(fev(22, 12, 0), 30000, 2);

        servico.aprovar(id);

        List<OutboxAprovacaoEntity> linhas = doPlano(id);
        assertThat(linhas).hasSize(1);
        OutboxAprovacaoEntity linha = linhas.getFirst();
        assertThat(linha.getStatus()).isEqualTo(Status.PENDENTE);
        assertThat(linha.getPublicadoEm()).isNull();
        assertThat(linha.getUltimoErro()).isNull();
        assertThat(UUID.fromString(linha.getEventId())).isNotNull();
        assertThat(linha.getCriadoEm()).isEqualTo(LocalDateTime.of(2026, 11, 1, 0, 0));

        JsonNode payload = json.readTree(linha.getPayloadJson());
        assertThat(payload.get("planoId").asLong()).isEqualTo(id);
        assertThat(payload.get("contractVersion").asText()).isEqualTo(AprovacaoEfetivada.VERSAO_CONTRATO);
        assertThat(payload.get("criadorId").asLong()).isEqualTo(payload.get("pilotoId").asLong()).isEqualTo(1L);
        assertThat(payload.get("origem").asText()).isEqualTo("POA");
        assertThat(payload.get("destino").asText()).isEqualTo("CWB");
        assertThat(payload.get("eventId").asText()).isEqualTo(linha.getEventId());
    }

    @Test
    void validarNaoInsereOutbox() {
        long id = planoPoaCwb(fev(23, 13, 0), 31000, 3);
        servico.validar(id);
        assertThat(doPlano(id)).isEmpty();
    }

    @Test
    void aprovacaoRecusadaNaoInsereOutbox() {
        long id = servico.criar(new NovoPlano(2L, "PT-CUR", "POA", "FLN", fev(24, 12, 0))).plano().id();
        servico.adicionarTrecho(id, new DadosTrecho("R1", 25000, fev(24, 12, 0), true, 1, 30));

        assertThatThrownBy(() -> servico.aprovar(id)).isInstanceOf(PlanoReprovadoException.class);
        assertThat(doPlano(id)).isEmpty();
    }
}
