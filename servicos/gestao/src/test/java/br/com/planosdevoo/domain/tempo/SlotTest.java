package br.com.planosdevoo.domain.tempo;

import br.com.planosdevoo.domain.DadosInvalidosException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SlotTest {

    private static LocalDateTime dia1(int h, int m) {
        return LocalDateTime.of(2026, 12, 1, h, m);
    }

    private static LocalDateTime dia2(int h, int m) {
        return LocalDateTime.of(2026, 12, 2, h, m);
    }

    private static List<LocalDateTime> inicios(Intervalo i) {
        return Slot.cobrindo(i).stream().map(Slot::inicio).toList();
    }

    @Test
    void usoParcialOcupaSlotsInteiros_exemploDoEnunciadoAerovia() {
        assertThat(inicios(new Intervalo(dia1(15, 52), dia1(17, 7))))
                .containsExactly(dia1(15, 0), dia1(16, 0), dia1(17, 0));
    }

    @Test
    void permanenciaDe20MinutosAs1550OcupaDoisSlots_exemploDoEnunciadoVaga() {
        assertThat(inicios(new Intervalo(dia1(15, 50), dia1(16, 10))))
                .containsExactly(dia1(15, 0), dia1(16, 0));
    }

    @Test
    void saidaExatamenteNaHoraCheiaNaoOcupaOSlotSeguinte() {
        assertThat(inicios(new Intervalo(dia1(15, 0), dia1(17, 0))))
                .containsExactly(dia1(15, 0), dia1(16, 0));
    }

    @Test
    void intervaloQueCruzaAMeiaNoiteGeraSlotsNoDiaSeguinte() {
        assertThat(inicios(new Intervalo(dia1(23, 30), dia2(0, 30))))
                .containsExactly(dia1(23, 0), dia2(0, 0));
    }

    @Test
    void slotPrecisaComecarNaHoraCheia() {
        assertThatThrownBy(() -> new Slot(dia1(15, 30))).isInstanceOf(DadosInvalidosException.class);
    }

    @Test
    void fimDoSlotEUmaHoraDepoisDoInicio() {
        assertThat(new Slot(dia1(15, 0)).fim()).isEqualTo(dia1(16, 0));
    }
}
