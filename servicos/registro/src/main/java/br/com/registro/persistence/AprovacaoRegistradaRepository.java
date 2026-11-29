package br.com.registro.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AprovacaoRegistradaRepository extends JpaRepository<AprovacaoRegistradaEntity, Long> {

    boolean existsByEventId(String eventId);

    Optional<AprovacaoRegistradaEntity> findByEventId(String eventId);

    List<AprovacaoRegistradaEntity> findByPlanoIdOrderByRecebidoEmAsc(long planoId);

    List<AprovacaoRegistradaEntity> findAllByOrderByRecebidoEmAsc();
}
