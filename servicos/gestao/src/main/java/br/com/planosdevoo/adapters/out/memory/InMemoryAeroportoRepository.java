package br.com.planosdevoo.adapters.out.memory;

import br.com.planosdevoo.application.port.out.AeroportoRepository;
import br.com.planosdevoo.domain.rede.Aeroporto;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Component
@ConditionalOnProperty(name = "app.cadastro.http.enabled", havingValue = "false")
class InMemoryAeroportoRepository implements AeroportoRepository {

    private final ConcurrentMap<String, Aeroporto> dados = new ConcurrentHashMap<>();

    InMemoryAeroportoRepository() {
        MalhaInicial.aeroportos().forEach(a -> dados.put(a.codigo(), a));
    }

    @Override
    public List<Aeroporto> listar() {
        return dados.values().stream().sorted(Comparator.comparing(Aeroporto::codigo)).toList();
    }

    @Override
    public Optional<Aeroporto> buscar(String codigo) {
        return Optional.ofNullable(dados.get(codigo));
    }

    @Override
    public boolean existe(String codigo) {
        return dados.containsKey(codigo);
    }

    @Override
    public Aeroporto salvar(Aeroporto aeroporto) {
        dados.put(aeroporto.codigo(), aeroporto);
        return aeroporto;
    }
}
