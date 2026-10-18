package br.com.planosdevoo.domain.tempo;

import br.com.planosdevoo.domain.DadosInvalidosException;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Slot de ocupação de uma hora, alinhado à hora cheia: [hh:00, hh+1:00). */
public record Slot(LocalDateTime inicio) implements Comparable<Slot> {

    public Slot {
        Objects.requireNonNull(inicio, "inicio");
        if (!inicio.truncatedTo(ChronoUnit.HOURS).equals(inicio)) {
            throw new DadosInvalidosException("Slot deve começar na hora cheia: " + inicio);
        }
    }

    public LocalDateTime fim() {
        return inicio.plusHours(1);
    }

    /** Slots que o intervalo intersecta; qualquer utilização parcial ocupa o slot inteiro. */
    public static List<Slot> cobrindo(Intervalo intervalo) {
        List<Slot> slots = new ArrayList<>();
        LocalDateTime atual = intervalo.inicio().truncatedTo(ChronoUnit.HOURS);
        while (atual.isBefore(intervalo.fim())) {
            slots.add(new Slot(atual));
            atual = atual.plusHours(1);
        }
        return slots;
    }

    @Override
    public int compareTo(Slot outro) {
        return inicio.compareTo(outro.inicio);
    }
}
