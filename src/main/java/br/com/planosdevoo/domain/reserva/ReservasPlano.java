package br.com.planosdevoo.domain.reserva;

import java.util.List;

/** Conjunto de reservas de um plano, efetivado integralmente na aprovação. */
public record ReservasPlano(List<ReservaAltitude> altitudes, List<ReservaVaga> vagas) {

    public ReservasPlano {
        altitudes = List.copyOf(altitudes);
        vagas = List.copyOf(vagas);
    }

    public boolean vazio() {
        return altitudes.isEmpty() && vagas.isEmpty();
    }
}
