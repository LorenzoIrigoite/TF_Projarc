package br.com.planosdevoo.application.port.out;

import br.com.planosdevoo.domain.frota.Aeronave;

import java.util.List;
import java.util.Optional;

public interface AeronaveRepository {

    List<Aeronave> listar();

    Optional<Aeronave> buscar(String prefixo);

    boolean existe(String prefixo);

    Aeronave salvar(Aeronave aeronave);
}
