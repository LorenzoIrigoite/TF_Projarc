package br.com.planosdevoo.domain.reserva;

import br.com.planosdevoo.domain.Altitude;
import br.com.planosdevoo.domain.tempo.Intervalo;
import br.com.planosdevoo.domain.tempo.Slot;

import java.util.Set;

/**
 * Porta usada pelas regras de disponibilidade para consultar as reservas efetivadas no momento.
 * Consulta por período (uma ida ao banco por recurso), não por slot.
 */
public interface ConsultaOcupacao {

    /** Slots do período em que a altitude da aerovia já está reservada. */
    Set<Slot> slotsOcupadosAltitude(String aeroviaId, Altitude altitude, Intervalo periodo);

    /** Slots do período em que a vaga do aeroporto já está reservada. */
    Set<Slot> slotsOcupadosVaga(String codigoAeroporto, int numeroVaga, Intervalo periodo);
}
