package br.com.planosdevoo.application.port.out;

import br.com.planosdevoo.domain.rede.Aerovia;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Aerovias são somente inseridas e consultadas: não há alteração nem exclusão. */
public interface AeroviaRepository {

    List<Aerovia> listar();

    Optional<Aerovia> buscar(String id);

    boolean existe(String id);

    Aerovia salvar(Aerovia aerovia);

    Map<String, Aerovia> buscarTodas(Collection<String> ids);
}
