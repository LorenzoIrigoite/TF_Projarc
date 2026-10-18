package br.com.planosdevoo.adapters.out.persistence.jpa;

import br.com.planosdevoo.adapters.out.persistence.entity.ReservaVagaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ReservaVagaJpaRepository extends JpaRepository<ReservaVagaEntity, Long> {

    List<ReservaVagaEntity> findByCodigoAeroportoAndNumeroVagaAndSlotInicioGreaterThanEqualAndSlotInicioLessThan(
            String codigoAeroporto, int numeroVaga, LocalDateTime de, LocalDateTime ate);

    List<ReservaVagaEntity> findByCodigoAeroportoAndSlotInicioGreaterThanEqualAndSlotInicioLessThanOrderBySlotInicio(
            String codigoAeroporto, LocalDateTime de, LocalDateTime ate);

    List<ReservaVagaEntity> findByPlanoIdOrderBySlotInicio(long planoId);

    @Modifying
    @Query("delete from ReservaVagaEntity r where r.planoId = :planoId")
    int removerDoPlano(@Param("planoId") long planoId);
}
