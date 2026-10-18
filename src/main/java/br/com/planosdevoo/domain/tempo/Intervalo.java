package br.com.planosdevoo.domain.tempo;

import br.com.planosdevoo.domain.DadosInvalidosException;

import java.time.LocalDateTime;
import java.util.Objects;

/** Intervalo semiaberto [inicio, fim). */
public record Intervalo(LocalDateTime inicio, LocalDateTime fim) {

    public Intervalo {
        Objects.requireNonNull(inicio, "inicio");
        Objects.requireNonNull(fim, "fim");
        if (!inicio.isBefore(fim)) {
            throw new DadosInvalidosException("Início do intervalo (" + inicio + ") deve ser anterior ao fim (" + fim + ")");
        }
    }

    public boolean contidoEm(Intervalo outro) {
        return !inicio.isBefore(outro.inicio) && !fim.isAfter(outro.fim);
    }

    public boolean intersecta(Intervalo outro) {
        return inicio.isBefore(outro.fim) && outro.inicio.isBefore(fim);
    }
}
