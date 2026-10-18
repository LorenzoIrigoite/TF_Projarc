package br.com.planosdevoo.application.port.out;

import br.com.planosdevoo.domain.frota.Piloto;

import java.util.List;
import java.util.Optional;

public interface PilotoRepository {

    List<Piloto> listar();

    Optional<Piloto> buscar(long id);

    Piloto salvar(Piloto piloto);
}
