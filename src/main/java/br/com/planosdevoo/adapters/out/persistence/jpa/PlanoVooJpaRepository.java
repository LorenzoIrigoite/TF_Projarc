package br.com.planosdevoo.adapters.out.persistence.jpa;

import br.com.planosdevoo.adapters.out.persistence.entity.PlanoVooEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PlanoVooJpaRepository extends JpaRepository<PlanoVooEntity, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PlanoVooEntity p where p.id = :id")
    Optional<PlanoVooEntity> buscarComLock(@Param("id") long id);

    List<PlanoVooEntity> findBySituacaoOrderById(String situacao);

    List<PlanoVooEntity> findAllByOrderById();
}
