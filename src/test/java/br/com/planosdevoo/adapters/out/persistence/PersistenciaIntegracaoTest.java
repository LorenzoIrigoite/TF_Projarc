package br.com.planosdevoo.adapters.out.persistence;

import br.com.planosdevoo.application.ConflitoReservaException;
import br.com.planosdevoo.application.port.out.AeronaveRepository;
import br.com.planosdevoo.application.port.out.AeroportoRepository;
import br.com.planosdevoo.application.port.out.AeroviaRepository;
import br.com.planosdevoo.application.port.out.PilotoRepository;
import br.com.planosdevoo.application.port.out.PlanoDeVooRepository;
import br.com.planosdevoo.application.port.out.ReservaRepository;
import br.com.planosdevoo.domain.Altitude;
import br.com.planosdevoo.domain.frota.AeronaveComercialCarga;
import br.com.planosdevoo.domain.frota.AeronaveComercialPassageiros;
import br.com.planosdevoo.domain.frota.AeronaveParticular;
import br.com.planosdevoo.domain.frota.Piloto;
import br.com.planosdevoo.domain.plano.PlanoDeVoo;
import br.com.planosdevoo.domain.plano.Pouso;
import br.com.planosdevoo.domain.plano.SituacaoPlano;
import br.com.planosdevoo.domain.plano.Sobrevoo;
import br.com.planosdevoo.domain.plano.Trecho;
import br.com.planosdevoo.domain.reserva.ReservaAltitude;
import br.com.planosdevoo.domain.reserva.ReservaVaga;
import br.com.planosdevoo.domain.reserva.ReservasPlano;
import br.com.planosdevoo.domain.tempo.Intervalo;
import br.com.planosdevoo.domain.tempo.Slot;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class PersistenciaIntegracaoTest {

    @Autowired AeroportoRepository aeroportos;
    @Autowired AeroviaRepository aerovias;
    @Autowired PilotoRepository pilotos;
    @Autowired AeronaveRepository aeronaves;
    @Autowired PlanoDeVooRepository planos;
    @Autowired ReservaRepository reservas;

    private static LocalDateTime dia(int d, int h, int m) {
        return LocalDateTime.of(2027, 1, d, h, m);
    }

    private PlanoDeVoo planoSalvo(LocalDateTime partida) {
        PlanoDeVoo plano = PlanoDeVoo.novo(1L, "PR-PAS", "POA", "CWB", partida);
        plano.definirPercurso(List.of(
                new Trecho("R1", new Altitude(30000), partida, new Sobrevoo()),
                new Trecho("R4", new Altitude(30000), partida.plusMinutes(28), new Pouso(2, 60))));
        return planos.salvar(plano);
    }

    @Test
    void malhaEFrotaIniciaisCarregadasPeloFlyway() {
        assertThat(aeroportos.listar()).extracting("codigo").containsExactlyInAnyOrder("POA", "FLN", "CWB", "GRU");
        assertThat(aeroportos.buscar("GRU")).get().extracting("quantidadeVagas").isEqualTo(115);
        assertThat(aerovias.listar()).hasSize(8);
        assertThat(aerovias.buscar("R4")).get().satisfies(a -> {
            assertThat(a.origem()).isEqualTo("FLN");
            assertThat(a.destino()).isEqualTo("CWB");
            assertThat(a.distanciaKm()).isEqualTo(245);
        });
        assertThat(pilotos.listar()).hasSizeGreaterThanOrEqualTo(4);
        assertThat(aeronaves.buscar("PT-PAR")).get().isInstanceOf(AeronaveParticular.class);
        assertThat(aeronaves.buscar("PR-PAX")).get().isInstanceOf(AeronaveComercialPassageiros.class);
        assertThat(aeronaves.buscar("PR-CRG")).get().isInstanceOf(AeronaveComercialCarga.class)
                .extracting("capacidadeToneladas").isEqualTo(20);
        assertThat(aerovias.buscarTodas(List.of("R1", "R2"))).containsOnlyKeys("R1", "R2");
    }

    @Test
    void novosPilotosRecebemIdentificadorGerado() {
        Piloto p = pilotos.salvar(new Piloto(null, "Eva Teste"));
        assertThat(p.id()).isNotNull().isGreaterThanOrEqualTo(100L);
        assertThat(pilotos.buscar(p.id())).get().extracting("nome").isEqualTo("Eva Teste");
    }

    @Test
    void planoComTrechosEhPersistidoERecuperado() {
        PlanoDeVoo salvo = planoSalvo(dia(4, 12, 0));
        assertThat(salvo.id()).isNotNull();

        PlanoDeVoo lido = planos.buscar(salvo.id()).orElseThrow();
        assertThat(lido.situacao()).isEqualTo(SituacaoPlano.EM_EDICAO);
        assertThat(lido.trechos()).isEqualTo(salvo.trechos());

        lido.removerTrecho(1);
        planos.salvar(lido);
        assertThat(planos.buscar(salvo.id()).orElseThrow().trechos())
                .containsExactly(new Trecho("R4", new Altitude(30000), dia(4, 12, 28), new Pouso(2, 60)));
        assertThat(planos.listar(Optional.of(SituacaoPlano.EM_EDICAO))).extracting(PlanoDeVoo::id).contains(salvo.id());
        assertThat(planos.listar(Optional.of(SituacaoPlano.CANCELADO))).extracting(PlanoDeVoo::id).doesNotContain(salvo.id());
        assertThat(planos.existeAlgum()).isTrue();
    }

    @Test
    void reservaDuplicadaDoMesmoRecursoESlotEhRejeitadaPeloBanco() {
        long a = planoSalvo(dia(5, 12, 0)).id();
        long b = planoSalvo(dia(5, 12, 0)).id();
        Slot slot = new Slot(dia(5, 12, 0));
        reservas.salvar(new ReservasPlano(List.of(new ReservaAltitude(a, "R1", new Altitude(30000), slot)), List.of()));

        assertThatThrownBy(() -> reservas.salvar(new ReservasPlano(
                List.of(new ReservaAltitude(b, "R1", new Altitude(31000), slot)),
                List.of(new ReservaVaga(b, "CWB", 2, slot), new ReservaVaga(b, "CWB", 2, slot)))))
                .isInstanceOf(ConflitoReservaException.class);
        assertThat(reservas.doPlano(b).vazio()).isTrue();
        assertThat(reservas.slotsOcupadosAltitude("R1", new Altitude(30000), new Intervalo(dia(5, 12, 30), dia(5, 13, 0)))).containsExactly(slot);
        assertThat(reservas.slotsOcupadosAltitude("R1", new Altitude(31000), new Intervalo(dia(5, 12, 0), dia(5, 13, 0)))).isEmpty();
    }

    @Test
    void consultaDeOcupacaoUsaFaixaSemiabertaERemocaoAfetaSoOPlano() {
        long a = planoSalvo(dia(6, 10, 0)).id();
        long b = planoSalvo(dia(6, 10, 0)).id();
        reservas.salvar(new ReservasPlano(
                List.of(new ReservaAltitude(a, "R2", new Altitude(30000), new Slot(dia(6, 10, 0))),
                        new ReservaAltitude(a, "R2", new Altitude(30000), new Slot(dia(6, 11, 0)))),
                List.of(new ReservaVaga(a, "POA", 3, new Slot(dia(6, 10, 0))))));
        reservas.salvar(new ReservasPlano(List.of(), List.of(new ReservaVaga(b, "POA", 4, new Slot(dia(6, 10, 0))))));

        assertThat(reservas.altitudesOcupadas("R2", dia(6, 10, 0), dia(6, 11, 0))).hasSize(1);
        assertThat(reservas.vagasOcupadas("POA", dia(6, 10, 0), dia(6, 11, 0))).hasSize(2);
        assertThat(reservas.slotsOcupadosVaga("POA", 3, new Intervalo(dia(6, 9, 30), dia(6, 10, 1)))).containsExactly(new Slot(dia(6, 10, 0)));
        assertThat(reservas.slotsOcupadosVaga("POA", 3, new Intervalo(dia(6, 9, 0), dia(6, 10, 0)))).as("fim exclusivo").isEmpty();

        reservas.removerDoPlano(a);
        assertThat(reservas.doPlano(a).vazio()).isTrue();
        assertThat(reservas.doPlano(b).vagas()).hasSize(1);
    }
}
