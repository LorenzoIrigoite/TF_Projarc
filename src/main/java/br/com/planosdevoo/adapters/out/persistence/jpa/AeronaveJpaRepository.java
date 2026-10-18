package br.com.planosdevoo.adapters.out.persistence.jpa;

import br.com.planosdevoo.adapters.out.persistence.entity.AeronaveEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AeronaveJpaRepository extends JpaRepository<AeronaveEntity, String> {
}
