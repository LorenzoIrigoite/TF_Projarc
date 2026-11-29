package br.com.planosdevoo.adapters.out.persistence.jpa;

import br.com.planosdevoo.adapters.out.persistence.entity.OutboxAprovacaoEntity;
import br.com.planosdevoo.adapters.out.persistence.entity.OutboxAprovacaoEntity.Status;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OutboxAprovacaoJpaRepository extends JpaRepository<OutboxAprovacaoEntity, Long> {

    Optional<OutboxAprovacaoEntity> findByEventId(String eventId);

    List<OutboxAprovacaoEntity> findByStatusOrderByCriadoEmAsc(Status status);

    long countByStatus(Status status);
}
