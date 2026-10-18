package br.com.planosdevoo.adapters.out.persistence.jpa;

import br.com.planosdevoo.adapters.out.persistence.entity.ReservaAltitudeEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ReservaAltitudeJpaRepository extends JpaRepository<ReservaAltitudeEntity, Long> {

    List<ReservaAltitudeEntity> findByAeroviaIdAndAltitudeAndSlotInicioGreaterThanEqualAndSlotInicioLessThan(
            String aeroviaId, int altitude, LocalDateTime de, LocalDateTime ate);

    List<ReservaAltitudeEntity> findByAeroviaIdAndSlotInicioGreaterThanEqualAndSlotInicioLessThanOrderBySlotInicio(
            String aeroviaId, LocalDateTime de, LocalDateTime ate);

    List<ReservaAltitudeEntity> findByPlanoIdOrderBySlotInicio(long planoId);

    @Modifying
    @Query("delete from ReservaAltitudeEntity r where r.planoId = :planoId")
    int removerDoPlano(@Param("planoId") long planoId);
}
