package br.com.planosdevoo.application.port.out;

import br.com.planosdevoo.domain.rede.Aeroporto;

import java.util.List;
import java.util.Optional;

public interface AeroportoRepository {

    List<Aeroporto> listar();

    Optional<Aeroporto> buscar(String codigo);

    boolean existe(String codigo);

    Aeroporto salvar(Aeroporto aeroporto);
}
