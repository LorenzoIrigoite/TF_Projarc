package br.com.planosdevoo.domain.frota;

import br.com.planosdevoo.domain.Altitude;
import br.com.planosdevoo.domain.tempo.Intervalo;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** Permite operar somente em um conjunto fechado de altitudes. */
public record AltitudesPermitidas(Set<Altitude> permitidas) implements RestricaoOperacao {

    public AltitudesPermitidas {
        permitidas = Set.copyOf(permitidas);
    }

    @Override
    public Optional<String> verificar(Altitude altitude, Intervalo usoAerovia) {
        if (permitidas.contains(altitude)) {
            return Optional.empty();
        }
        String lista = permitidas.stream().sorted().map(a -> String.valueOf(a.pes())).collect(Collectors.joining(", "));
        return Optional.of("Altitude " + altitude.pes() + " não permitida; permitidas: " + lista + " pés");
    }
}
