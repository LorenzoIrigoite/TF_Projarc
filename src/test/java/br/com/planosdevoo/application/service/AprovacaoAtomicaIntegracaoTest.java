package br.com.planosdevoo.application.service;

import br.com.planosdevoo.application.ConflitoReservaException;
import br.com.planosdevoo.application.port.out.ReservaRepository;
import br.com.planosdevoo.domain.plano.SituacaoPlano;
import br.com.planosdevoo.domain.reserva.ReservaVaga;
import br.com.planosdevoo.domain.reserva.ReservasPlano;
import br.com.planosdevoo.domain.tempo.Slot;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;

/**
 * Simula a condição de corrida em que outra aprovação reserva um recurso entre a validação e a
 * gravação das reservas: a validação "não vê" a ocupação, mas a restrição UNIQUE do banco
 * rejeita a gravação e toda a transação é desfeita.
 */
@SpringBootTest(properties = "app.relogio.instante-fixo=2026-11-01T00:00:00")
@ActiveProfiles("test")
class AprovacaoAtomicaIntegracaoTest {

    @Autowired PlanoDeVooService servico;
    @MockitoSpyBean ReservaRepository reservas;

    @Test
    void conflitoDetectadoPeloBancoDesfazTodasAsReservasDaTentativa() {
        LocalDateTime partida = LocalDateTime.of(2027, 3, 1, 12, 0);
        long outro = servico.criar(new NovoPlano(2L, "PR-PAX", "POA", "CWB", partida)).plano().id();
        reservas.salvar(new ReservasPlano(List.of(), List.of(new ReservaVaga(outro, "CWB", 2, new Slot(partida.plusHours(1))))));

        long id = servico.criar(new NovoPlano(1L, "PR-PAS", "POA", "CWB", partida)).plano().id();
        servico.definirPercurso(id, List.of(
                new DadosTrecho("R1", 30000, partida, false, null, null),
                new DadosTrecho("R4", 30000, partida.plusMinutes(28), true, 2, 60)));
        doReturn(Set.of()).when(reservas).slotsOcupadosAltitude(anyString(), any(), any());
        doReturn(Set.of()).when(reservas).slotsOcupadosVaga(anyString(), anyInt(), any());

        assertThatThrownBy(() -> servico.aprovar(id)).isInstanceOf(ConflitoReservaException.class);

        assertThat(servico.reservas(id).vazio()).as("nenhuma reserva parcial (altitudes incluídas)").isTrue();
        assertThat(servico.buscar(id).plano().situacao()).isEqualTo(SituacaoPlano.EM_EDICAO);
    }
}
