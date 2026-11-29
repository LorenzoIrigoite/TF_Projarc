package br.com.planosdevoo.domain.frota;

import br.com.planosdevoo.domain.Altitude;
import br.com.planosdevoo.domain.tempo.Intervalo;

import java.util.Optional;

/** Exige altitude igual ou superior a um mínimo (o máximo é o da faixa de {@link Altitude}). */
public record AltitudeMinima(Altitude minima) implements RestricaoOperacao {

    @Override
    public Optional<String> verificar(Altitude altitude, Intervalo usoAerovia) {
        if (altitude.compareTo(minima) >= 0) {
            return Optional.empty();
        }
        return Optional.of("Altitude " + altitude.pes() + " abaixo da mínima de " + minima.pes() + " pés");
    }
}
