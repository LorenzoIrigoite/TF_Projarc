package br.com.planosdevoo.domain.frota;

import br.com.planosdevoo.domain.Altitude;
import br.com.planosdevoo.domain.DadosInvalidosException;
import br.com.planosdevoo.domain.tempo.Intervalo;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AeronaveTest {

    private static final Aeronave PARTICULAR = new AeronaveParticular("PT-PAR", 500, 1500, "AeroManutenção Sul");
    private static final Aeronave PASSAGEIROS = new AeronaveComercialPassageiros("PR-PAX", 850, 3000, "Voa Sul", 180);
    private static final Aeronave CARGA = new AeronaveComercialCarga("PR-CRG", 750, 2500, "TransCarga", 20);

    private static Intervalo uso(int h1, int m1, int h2, int m2) {
        return new Intervalo(LocalDateTime.of(2026, 12, 1, h1, m1), LocalDateTime.of(2026, 12, 1, h2, m2));
    }

    private static final Intervalo MANHA = uso(10, 0, 11, 0);

    @Test
    void particularOperaSomenteEm25_26e27MilPes() {
        assertThat(PARTICULAR.verificarOperacao(new Altitude(26000), MANHA)).isEmpty();
        assertThat(PARTICULAR.verificarOperacao(new Altitude(28000), MANHA)).hasSize(1);
        assertThat(PARTICULAR.categoria()).isEqualTo(CategoriaAeronave.PARTICULAR);
    }

    @Test
    void passageirosOperaA28MilPesOuMais() {
        assertThat(PASSAGEIROS.verificarOperacao(new Altitude(27000), MANHA)).hasSize(1);
        assertThat(PASSAGEIROS.verificarOperacao(new Altitude(28000), MANHA)).isEmpty();
        assertThat(PASSAGEIROS.verificarOperacao(new Altitude(35000), MANHA)).isEmpty();
    }

    @Test
    void cargaOperaQualquerAltitudeSomenteEntreMeiaNoiteESeisHoras() {
        Altitude qualquer = new Altitude(25000);
        assertThat(CARGA.verificarOperacao(qualquer, uso(2, 0, 3, 10))).isEmpty();
        assertThat(CARGA.verificarOperacao(qualquer, uso(5, 0, 6, 0))).isEmpty();
        assertThat(CARGA.verificarOperacao(qualquer, uso(5, 0, 6, 1))).hasSize(1);
        assertThat(CARGA.verificarOperacao(qualquer, MANHA)).hasSize(1);
    }

    @Test
    void cargaNaoPodeEntrarNaMadrugadaVindaDoDiaAnterior() {
        Intervalo cruzando = new Intervalo(LocalDateTime.of(2026, 12, 1, 23, 30), LocalDateTime.of(2026, 12, 2, 0, 20));
        assertThat(CARGA.verificarOperacao(new Altitude(30000), cruzando)).hasSize(1);
    }

    @Test
    void autonomiaConsideraMargemDe15PorCento() {
        Aeronave curta = new AeronaveParticular("PT-CUR", 400, 400, "Oficina Curta");
        assertThat(curta.dentroDaAutonomia(340)).isTrue();
        assertThat(curta.dentroDaAutonomia(341)).isFalse();
        assertThat(curta.alcanceSeguroKm()).isEqualTo(340);
    }

    @Test
    void validaDadosBasicos() {
        assertThatThrownBy(() -> new AeronaveParticular("ABC", 500, 1500, "X")).isInstanceOf(DadosInvalidosException.class);
        assertThatThrownBy(() -> new AeronaveParticular("PT-ABC", 0, 1500, "X")).isInstanceOf(DadosInvalidosException.class);
        assertThatThrownBy(() -> new AeronaveComercialCarga("PR-ABC", 500, 1500, "X", 0)).isInstanceOf(DadosInvalidosException.class);
    }
}
