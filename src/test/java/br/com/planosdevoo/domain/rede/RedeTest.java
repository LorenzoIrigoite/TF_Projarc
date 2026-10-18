package br.com.planosdevoo.domain.rede;

import br.com.planosdevoo.domain.DadosInvalidosException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RedeTest {

    @Test
    void duracaoDaAeroviaArredondaParaCimaAoMinuto() {
        Aerovia r1 = new Aerovia("R1", "POA", "FLN", 363);
        assertThat(r1.duracaoMinutos(500)).isEqualTo(44);  // 43,56 min
        assertThat(r1.duracaoMinutos(850)).isEqualTo(26);  // 25,62 min
        assertThat(new Aerovia("R6", "CWB", "GRU", 360).duracaoMinutos(600)).isEqualTo(36); // exato
    }

    @Test
    void aeroviaNaoPodeLigarUmAeroportoAEleMesmo() {
        assertThatThrownBy(() -> new Aerovia("RX", "POA", "POA", 10)).isInstanceOf(DadosInvalidosException.class);
    }

    @Test
    void aeroviaExigeDistanciaPositiva() {
        assertThatThrownBy(() -> new Aerovia("RX", "POA", "FLN", 0)).isInstanceOf(DadosInvalidosException.class);
    }

    @Test
    void vagasSaoNumeradasDeUmAteAQuantidade() {
        Aeroporto poa = new Aeroporto("POA", "Salgado Filho", 41);
        assertThat(poa.possuiVaga(0)).isFalse();
        assertThat(poa.possuiVaga(1)).isTrue();
        assertThat(poa.possuiVaga(41)).isTrue();
        assertThat(poa.possuiVaga(42)).isFalse();
        assertThat(poa.rotuloVaga(7)).isEqualTo("POA-07");
    }

    @Test
    void codigoDoAeroportoTemTresOuQuatroLetrasMaiusculas() {
        assertThatThrownBy(() -> new Aeroporto("po", "X", 1)).isInstanceOf(DadosInvalidosException.class);
        assertThatThrownBy(() -> new Aeroporto("POA", "X", 0)).isInstanceOf(DadosInvalidosException.class);
        assertThat(new Aeroporto("SBPA", "X", 1).codigo()).isEqualTo("SBPA");
    }
}
