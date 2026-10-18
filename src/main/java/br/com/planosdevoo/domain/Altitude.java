package br.com.planosdevoo.domain;

import java.util.List;
import java.util.stream.IntStream;

/** Altitude de voo em pés: de 25.000 a 35.000, inclusive, em incrementos de 1.000. */
public record Altitude(int pes) implements Comparable<Altitude> {

    public static final int MINIMA = 25000;
    public static final int MAXIMA = 35000;
    public static final int PASSO = 1000;

    public Altitude {
        if (pes < MINIMA || pes > MAXIMA || pes % PASSO != 0) {
            throw new DadosInvalidosException("Altitude " + pes + " inválida: use de " + MINIMA + " a " + MAXIMA
                    + " pés em incrementos de " + PASSO);
        }
    }

    public static List<Altitude> todas() {
        return IntStream.rangeClosed(MINIMA / PASSO, MAXIMA / PASSO).mapToObj(n -> new Altitude(n * PASSO)).toList();
    }

    @Override
    public int compareTo(Altitude outra) {
        return Integer.compare(pes, outra.pes);
    }

    @Override
    public String toString() {
        return pes + " pés";
    }
}
