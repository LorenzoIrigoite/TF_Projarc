package br.com.planosdevoo.application.service;

import br.com.planosdevoo.application.RecursoDuplicadoException;
import br.com.planosdevoo.application.RecursoNaoEncontradoException;
import br.com.planosdevoo.application.port.out.PlanoDeVooRepository;
import br.com.planosdevoo.application.port.out.ReservaRepository;
import br.com.planosdevoo.domain.Altitude;
import br.com.planosdevoo.domain.DadosInvalidosException;
import br.com.planosdevoo.domain.frota.AeronaveParticular;
import br.com.planosdevoo.domain.plano.PlanoDeVoo;
import br.com.planosdevoo.domain.rede.Aeroporto;
import br.com.planosdevoo.domain.rede.Aerovia;
import br.com.planosdevoo.domain.reserva.ReservaAltitude;
import br.com.planosdevoo.domain.reserva.ReservaVaga;
import br.com.planosdevoo.domain.reserva.ReservasPlano;
import br.com.planosdevoo.domain.tempo.Slot;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class ServicosCadastroIntegracaoTest {

    @Autowired RedeAereaService rede;
    @Autowired FrotaService frota;
    @Autowired DisponibilidadeService disponibilidade;
    @Autowired PlanoDeVooRepository planos;
    @Autowired ReservaRepository reservas;

    private static LocalDateTime em(int h, int m) {
        return LocalDateTime.of(2027, 1, 5, h, m);
    }

    @Test
    void novosAeroportosEAeroviasSaoIncorporadosSemAlterarALogica() {
        rede.cadastrarAeroporto(new Aeroporto("BSB", "Brasília", 30));
        rede.cadastrarAerovia(new Aerovia("R9", "GRU", "BSB", 870));

        assertThat(rede.listarAeroportos()).extracting(Aeroporto::codigo).contains("BSB");
        assertThat(rede.buscarAerovia("R9").destino()).isEqualTo("BSB");
        assertThat(rede.listarAerovias("GRU", null)).extracting(Aerovia::id).contains("R3", "R7", "R9");
        assertThat(rede.listarAerovias(null, "BSB")).extracting(Aerovia::id).containsExactly("R9");
    }

    @Test
    void aeroviaExistenteNaoPodeSerSubstituida() {
        assertThatThrownBy(() -> rede.cadastrarAerovia(new Aerovia("R1", "POA", "GRU", 1)))
                .isInstanceOf(RecursoDuplicadoException.class);
        assertThat(rede.buscarAerovia("R1").destino()).isEqualTo("FLN");
    }

    @Test
    void aeroviaComAeroportoInexistente() {
        assertThatThrownBy(() -> rede.cadastrarAerovia(new Aerovia("R99", "POA", "XXX", 10)))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void aeroportoDuplicadoEConsultaInexistente() {
        assertThatThrownBy(() -> rede.cadastrarAeroporto(new Aeroporto("POA", "Outro", 1)))
                .isInstanceOf(RecursoDuplicadoException.class);
        assertThatThrownBy(() -> rede.buscarAeroporto("ZZZ")).isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void cadastroDePilotosEAeronaves() {
        assertThat(frota.cadastrarPiloto("Fernanda Alves").id()).isNotNull();
        frota.cadastrarAeronave(new AeronaveParticular("PT-NEW", 450, 1000, "Oficina Nova"));
        assertThat(frota.buscarAeronave("PT-NEW")).isInstanceOf(AeronaveParticular.class);
        assertThatThrownBy(() -> frota.cadastrarAeronave(new AeronaveParticular("PT-PAR", 450, 1000, "X")))
                .isInstanceOf(RecursoDuplicadoException.class);
        assertThatThrownBy(() -> frota.buscarPiloto(99999)).isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void disponibilidadeRefleteAsReservasDoPeriodo() {
        long planoId = planos.salvar(PlanoDeVoo.novo(1L, "PR-PAS", "POA", "FLN", em(10, 0))).id();
        reservas.salvar(new ReservasPlano(
                List.of(new ReservaAltitude(planoId, "R1", new Altitude(30000), new Slot(em(10, 0)))),
                List.of(new ReservaVaga(planoId, "POA", 3, new Slot(em(11, 0))))));

        DisponibilidadeAltitudes alt = disponibilidade.altitudes("R1", em(10, 30), em(11, 30));
        assertThat(alt.slots()).extracting(Slot::inicio).containsExactly(em(10, 0), em(11, 0));
        assertThat(alt.altitudesLivres()).hasSize(10).doesNotContain(new Altitude(30000));
        assertThat(alt.ocupadas()).singleElement().satisfies(o -> {
            assertThat(o.altitude()).isEqualTo(new Altitude(30000));
            assertThat(o.planos()).containsExactly(planoId);
        });

        DisponibilidadeVagas vagas = disponibilidade.vagas("POA", em(10, 30), em(11, 30));
        assertThat(vagas.totalVagas()).isEqualTo(41);
        assertThat(vagas.vagasLivres()).hasSize(40).doesNotContain(3);
        assertThat(vagas.ocupadas()).singleElement().extracting(OcupacaoVaga::rotulo).isEqualTo("POA-03");

        assertThat(disponibilidade.vagas("POA", em(10, 0), em(11, 0)).vagasLivres()).hasSize(41);
    }

    @Test
    void disponibilidadeExigePeriodoValidoERecursoExistente() {
        assertThatThrownBy(() -> disponibilidade.altitudes("R1", em(11, 0), em(10, 0))).isInstanceOf(DadosInvalidosException.class);
        assertThatThrownBy(() -> disponibilidade.altitudes("R404", em(10, 0), em(11, 0))).isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> disponibilidade.vagas("ZZZ", em(10, 0), em(11, 0))).isInstanceOf(RecursoNaoEncontradoException.class);
    }
}
