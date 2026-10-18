package br.com.planosdevoo.domain.reserva;

import br.com.planosdevoo.domain.tempo.Slot;

/** Ocupação de uma vaga de estacionamento de um aeroporto durante um slot. */
public record ReservaVaga(long planoId, String codigoAeroporto, int numeroVaga, Slot slot) {
}
