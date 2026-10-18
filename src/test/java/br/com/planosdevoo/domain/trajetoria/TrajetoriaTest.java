package br.com.planosdevoo.domain.trajetoria;

import br.com.planosdevoo.domain.Altitude;
import br.com.planosdevoo.domain.plano.PlanoDeVoo;
import br.com.planosdevoo.domain.reserva.ReservaAltitude;
import br.com.planosdevoo.domain.reserva.ReservaVaga;
import br.com.planosdevoo.domain.reserva.ReservasPlano;
import br.com.planosdevoo.domain.tempo.Intervalo;
import br.com.planosdevoo.domain.tempo.Slot;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static br.com.planosdevoo.domain.Fixtures.*;
import static org.assertj.core.api.Assertions.assertThat;

class TrajetoriaTest {

    @Test
    void calculaChegadasEEntradasEsperadasComSobrevooEPouso() {
        PlanoDeVoo plano = PlanoDeVoo.novo(1L, "PR-PAS", "POA", "CWB", em(12, 0));
        plano.definirPercurso(List.of(
                trecho("R1", 30000, em(12, 0), sobrevoo()),
                trecho("R4", 30000, em(12, 28), pouso(2, 60))));

        Trajetoria t = Trajetoria.calcular(plano, PR_PAS, AEROVIAS);

        TrechoCalculado t1 = t.trechos().get(0);
        assertThat(t1.ordem()).isEqualTo(1);
        assertThat(t1.duracaoMinutos()).isEqualTo(28);
        assertThat(t1.entradaEsperada()).isEqualTo(em(12, 0));
        assertThat(t1.chegadaCalculada()).isEqualTo(em(12, 28));
        assertThat(t1.permanencia()).isEmpty();
        assertThat(t1.saida()).isEqualTo(em(12, 28));

        TrechoCalculado t2 = t.trechos().get(1);
        assertThat(t2.entradaEsperada()).isEqualTo(em(12, 28));
        assertThat(t2.chegadaCalculada()).isEqualTo(em(12, 47));
        assertThat(t2.permanencia()).contains(new Intervalo(em(12, 47), em(13, 47)));
        assertThat(t2.saida()).isEqualTo(em(13, 47));
        assertThat(t.chegadaFinal()).contains(em(12, 47));
    }

    @Test
    void reservasNecessariasCobremTodosOsSlotsDeAeroviaEDeVaga() {
        PlanoDeVoo plano = PlanoDeVoo.novo(1L, "PR-PAS", "POA", "CWB", em(12, 0));
        plano.definirPercurso(List.of(
                trecho("R1", 30000, em(12, 0), sobrevoo()),
                trecho("R4", 30000, em(12, 28), pouso(2, 60))));

        ReservasPlano r = Trajetoria.calcular(plano, PR_PAS, AEROVIAS).reservasNecessarias(7L);

        Altitude a30 = new Altitude(30000);
        assertThat(r.altitudes()).containsExactly(
                new ReservaAltitude(7L, "R1", a30, new Slot(em(12, 0))),
                new ReservaAltitude(7L, "R4", a30, new Slot(em(12, 0))));
        assertThat(r.vagas()).containsExactly(
                new ReservaVaga(7L, "CWB", 2, new Slot(em(12, 0))),
                new ReservaVaga(7L, "CWB", 2, new Slot(em(13, 0))));
    }

    @Test
    void permanenciaFinalPodeAvancarParaODiaSeguinte() {
        PlanoDeVoo plano = PlanoDeVoo.novo(2L, "PR-PAX", "FLN", "POA", em(18, 30));
        plano.definirPercurso(List.of(trecho("R8", 29000, em(18, 30), pouso(2, 600))));

        Trajetoria t = Trajetoria.calcular(plano, PR_PAX, AEROVIAS);

        assertThat(t.trechos().get(0).chegadaCalculada()).isEqualTo(em(18, 56));
        assertThat(t.trechos().get(0).saida()).isEqualTo(LocalDateTime.of(2026, 12, 2, 4, 56));
        List<ReservaVaga> vagas = t.reservasNecessarias(1L).vagas();
        assertThat(vagas).hasSize(11);
        assertThat(vagas.get(0).slot().inicio()).isEqualTo(em(18, 0));
        assertThat(vagas.get(10).slot().inicio()).isEqualTo(LocalDateTime.of(2026, 12, 2, 4, 0));
    }

    @Test
    void chegadaUsaAEntradaInformadaMesmoQuandoDivergeDaEsperada() {
        PlanoDeVoo plano = PlanoDeVoo.novo(1L, "PR-PAS", "POA", "CWB", em(12, 0));
        plano.definirPercurso(List.of(
                trecho("R1", 30000, em(12, 0), sobrevoo()),
                trecho("R4", 30000, em(12, 40), pouso(2, 60))));

        TrechoCalculado t2 = Trajetoria.calcular(plano, PR_PAS, AEROVIAS).trechos().get(1);

        assertThat(t2.entradaEsperada()).isEqualTo(em(12, 28));
        assertThat(t2.chegadaCalculada()).isEqualTo(em(12, 59));
        assertThat(t2.usoAerovia()).isEqualTo(new Intervalo(em(12, 40), em(12, 59)));
    }
}
