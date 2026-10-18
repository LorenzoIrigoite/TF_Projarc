package br.com.planosdevoo.domain.reserva;

import br.com.planosdevoo.domain.Altitude;
import br.com.planosdevoo.domain.tempo.Slot;

/** Ocupação de uma altitude de uma aerovia durante um slot. */
public record ReservaAltitude(long planoId, String aeroviaId, Altitude altitude, Slot slot) {
}
