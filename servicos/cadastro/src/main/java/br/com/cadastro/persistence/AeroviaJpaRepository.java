package br.com.cadastro.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AeroviaJpaRepository extends JpaRepository<AeroviaEntity, String> {

    List<AeroviaEntity> findByOrigemOrderById(String origem);

    List<AeroviaEntity> findByDestinoOrderById(String destino);

    List<AeroviaEntity> findByOrigemAndDestinoOrderById(String origem, String destino);
}
