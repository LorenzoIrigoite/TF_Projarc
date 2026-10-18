package br.com.planosdevoo.domain.reserva;

import br.com.planosdevoo.domain.Altitude;
import br.com.planosdevoo.domain.tempo.Slot;

/** Porta usada pelas regras de disponibilidade para consultar reservas efetivadas no momento. */
public interface ConsultaOcupacao {

    boolean altitudeOcupada(String aeroviaId, Altitude altitude, Slot slot);

    boolean vagaOcupada(String codigoAeroporto, int numeroVaga, Slot slot);
}
