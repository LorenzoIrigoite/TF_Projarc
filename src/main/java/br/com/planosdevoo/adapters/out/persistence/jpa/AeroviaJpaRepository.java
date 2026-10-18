package br.com.planosdevoo.adapters.out.persistence.jpa;

import br.com.planosdevoo.adapters.out.persistence.entity.AeroviaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AeroviaJpaRepository extends JpaRepository<AeroviaEntity, String> {
}
