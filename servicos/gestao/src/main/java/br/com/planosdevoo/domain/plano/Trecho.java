package br.com.planosdevoo.domain.plano;

import br.com.planosdevoo.domain.Altitude;

import java.time.LocalDateTime;
import java.util.Objects;

/** Trecho do percurso: aerovia percorrida, altitude, entrada prevista e passagem no destino. */
public record Trecho(String aeroviaId, Altitude altitude, LocalDateTime entradaPrevista, Passagem passagem) {

    public Trecho {
        Objects.requireNonNull(aeroviaId, "aeroviaId");
        Objects.requireNonNull(altitude, "altitude");
        Objects.requireNonNull(entradaPrevista, "entradaPrevista");
        Objects.requireNonNull(passagem, "passagem");
    }

    public boolean terminaEmPouso() {
        return passagem instanceof Pouso;
    }
}
