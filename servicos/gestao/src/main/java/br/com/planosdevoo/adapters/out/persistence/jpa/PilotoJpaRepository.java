package br.com.planosdevoo.adapters.out.persistence.jpa;

import br.com.planosdevoo.adapters.out.persistence.entity.PilotoEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PilotoJpaRepository extends JpaRepository<PilotoEntity, Long> {
}
