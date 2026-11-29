package br.com.planosdevoo.application.port.out;

import br.com.planosdevoo.domain.reserva.ConsultaOcupacao;
import br.com.planosdevoo.domain.reserva.ReservaAltitude;
import br.com.planosdevoo.domain.reserva.ReservaVaga;
import br.com.planosdevoo.domain.reserva.ReservasPlano;

import java.time.LocalDateTime;
import java.util.List;

public interface ReservaRepository extends ConsultaOcupacao {

    /**
     * Grava todas as reservas ou nenhuma.
     *
     * @throws br.com.planosdevoo.application.ConflitoReservaException se algum recurso já estiver reservado
     */
    void salvar(ReservasPlano reservas);

    void removerDoPlano(long planoId);

    ReservasPlano doPlano(long planoId);

    /** Reservas cujo slot começa em [de, ate). */
    List<ReservaAltitude> altitudesOcupadas(String aeroviaId, LocalDateTime de, LocalDateTime ate);

    /** Reservas cujo slot começa em [de, ate). */
    List<ReservaVaga> vagasOcupadas(String codigoAeroporto, LocalDateTime de, LocalDateTime ate);
}
