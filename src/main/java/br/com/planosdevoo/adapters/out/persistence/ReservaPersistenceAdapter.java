package br.com.planosdevoo.adapters.out.persistence;

import br.com.planosdevoo.adapters.out.persistence.entity.ReservaAltitudeEntity;
import br.com.planosdevoo.adapters.out.persistence.entity.ReservaVagaEntity;
import br.com.planosdevoo.adapters.out.persistence.jpa.ReservaAltitudeJpaRepository;
import br.com.planosdevoo.adapters.out.persistence.jpa.ReservaVagaJpaRepository;
import br.com.planosdevoo.application.ConflitoReservaException;
import br.com.planosdevoo.application.port.out.ReservaRepository;
import br.com.planosdevoo.domain.Altitude;
import br.com.planosdevoo.domain.reserva.ReservaAltitude;
import br.com.planosdevoo.domain.reserva.ReservaVaga;
import br.com.planosdevoo.domain.reserva.ReservasPlano;
import br.com.planosdevoo.domain.tempo.Slot;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Reservas de altitudes e vagas. As restrições UNIQUE do banco são a garantia final contra
 * reservas duplicadas: uma violação vira {@link ConflitoReservaException} e desfaz a transação.
 */
@Component
class ReservaPersistenceAdapter implements ReservaRepository {

    private final ReservaAltitudeJpaRepository altitudes;
    private final ReservaVagaJpaRepository vagas;

    ReservaPersistenceAdapter(ReservaAltitudeJpaRepository altitudes, ReservaVagaJpaRepository vagas) {
        this.altitudes = altitudes;
        this.vagas = vagas;
    }

    @Override
    @Transactional
    public void salvar(ReservasPlano reservas) {
        try {
            altitudes.saveAllAndFlush(reservas.altitudes().stream()
                    .map(r -> new ReservaAltitudeEntity(r.planoId(), r.aeroviaId(), r.altitude().pes(), r.slot().inicio()))
                    .toList());
            vagas.saveAllAndFlush(reservas.vagas().stream()
                    .map(r -> new ReservaVagaEntity(r.planoId(), r.codigoAeroporto(), r.numeroVaga(), r.slot().inicio()))
                    .toList());
        } catch (DataIntegrityViolationException e) {
            throw new ConflitoReservaException(
                    "Um ou mais recursos foram reservados por outra operação durante a aprovação; nenhuma reserva foi efetivada");
        }
    }

    @Override
    @Transactional
    public void removerDoPlano(long planoId) {
        altitudes.removerDoPlano(planoId);
        vagas.removerDoPlano(planoId);
    }

    @Override
    public ReservasPlano doPlano(long planoId) {
        return new ReservasPlano(
                altitudes.findByPlanoIdOrderBySlotInicio(planoId).stream().map(ReservaPersistenceAdapter::paraDominio).toList(),
                vagas.findByPlanoIdOrderBySlotInicio(planoId).stream().map(ReservaPersistenceAdapter::paraDominio).toList());
    }

    @Override
    public List<ReservaAltitude> altitudesOcupadas(String aeroviaId, LocalDateTime de, LocalDateTime ate) {
        return altitudes.findByAeroviaIdAndSlotInicioGreaterThanEqualAndSlotInicioLessThanOrderBySlotInicio(aeroviaId, de, ate)
                .stream().map(ReservaPersistenceAdapter::paraDominio).toList();
    }

    @Override
    public List<ReservaVaga> vagasOcupadas(String codigoAeroporto, LocalDateTime de, LocalDateTime ate) {
        return vagas.findByCodigoAeroportoAndSlotInicioGreaterThanEqualAndSlotInicioLessThanOrderBySlotInicio(codigoAeroporto, de, ate)
                .stream().map(ReservaPersistenceAdapter::paraDominio).toList();
    }

    @Override
    public boolean altitudeOcupada(String aeroviaId, Altitude altitude, Slot slot) {
        return altitudes.existsByAeroviaIdAndAltitudeAndSlotInicio(aeroviaId, altitude.pes(), slot.inicio());
    }

    @Override
    public boolean vagaOcupada(String codigoAeroporto, int numeroVaga, Slot slot) {
        return vagas.existsByCodigoAeroportoAndNumeroVagaAndSlotInicio(codigoAeroporto, numeroVaga, slot.inicio());
    }

    private static ReservaAltitude paraDominio(ReservaAltitudeEntity e) {
        return new ReservaAltitude(e.getPlanoId(), e.getAeroviaId(), new Altitude(e.getAltitude()), new Slot(e.getSlotInicio()));
    }

    private static ReservaVaga paraDominio(ReservaVagaEntity e) {
        return new ReservaVaga(e.getPlanoId(), e.getCodigoAeroporto(), e.getNumeroVaga(), new Slot(e.getSlotInicio()));
    }
}
