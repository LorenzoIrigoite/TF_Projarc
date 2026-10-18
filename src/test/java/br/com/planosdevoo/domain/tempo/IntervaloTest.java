package br.com.planosdevoo.domain.tempo;

import br.com.planosdevoo.domain.DadosInvalidosException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IntervaloTest {

    private static LocalDateTime h(int hora, int min) {
        return LocalDateTime.of(2026, 12, 1, hora, min);
    }

    @Test
    void inicioPrecisaSerAnteriorAoFim() {
        assertThatThrownBy(() -> new Intervalo(h(10, 0), h(10, 0))).isInstanceOf(DadosInvalidosException.class);
        assertThatThrownBy(() -> new Intervalo(h(11, 0), h(10, 0))).isInstanceOf(DadosInvalidosException.class);
    }

    @Test
    void contidoEmAceitaFimIgualAoFimDoOutro() {
        Intervalo janela = new Intervalo(h(0, 0), h(6, 0));
        assertThat(new Intervalo(h(1, 0), h(6, 0)).contidoEm(janela)).isTrue();
        assertThat(new Intervalo(h(5, 30), h(6, 1)).contidoEm(janela)).isFalse();
    }

    @Test
    void intervalosAdjacentesNaoSeIntersectam() {
        assertThat(new Intervalo(h(10, 0), h(11, 0)).intersecta(new Intervalo(h(11, 0), h(12, 0)))).isFalse();
        assertThat(new Intervalo(h(10, 0), h(11, 1)).intersecta(new Intervalo(h(11, 0), h(12, 0)))).isTrue();
    }
}
