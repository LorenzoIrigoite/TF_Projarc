package br.com.planosdevoo.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AltitudeTest {

    @Test
    void aceitaLimitesDaFaixa() {
        assertThat(new Altitude(25000).pes()).isEqualTo(25000);
        assertThat(new Altitude(35000).pes()).isEqualTo(35000);
    }

    @Test
    void rejeitaForaDaFaixaOuForaDoIncremento() {
        assertThatThrownBy(() -> new Altitude(24000)).isInstanceOf(DadosInvalidosException.class);
        assertThatThrownBy(() -> new Altitude(36000)).isInstanceOf(DadosInvalidosException.class);
        assertThatThrownBy(() -> new Altitude(25500)).isInstanceOf(DadosInvalidosException.class);
    }

    @Test
    void todasAsAltitudesDisponiveis() {
        assertThat(Altitude.todas()).hasSize(11).first().isEqualTo(new Altitude(25000));
    }
}
