package br.com.planosdevoo.adapters.out.memory;

import br.com.planosdevoo.application.port.out.AeroviaRepository;
import br.com.planosdevoo.domain.rede.Aerovia;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@ConditionalOnProperty(name = "app.cadastro.http.enabled", havingValue = "false")
class InMemoryAeroviaRepository implements AeroviaRepository {

    private final ConcurrentMap<String, Aerovia> dados = new ConcurrentHashMap<>();

    InMemoryAeroviaRepository() {
        MalhaInicial.aerovias().forEach(a -> dados.put(a.id(), a));
    }

    @Override
    public List<Aerovia> listar() {
        return dados.values().stream().sorted(Comparator.comparing(Aerovia::id)).toList();
    }

    @Override
    public Optional<Aerovia> buscar(String id) {
        return Optional.ofNullable(dados.get(id));
    }

    @Override
    public boolean existe(String id) {
        return dados.containsKey(id);
    }

    @Override
    public Aerovia salvar(Aerovia aerovia) {
        dados.put(aerovia.id(), aerovia);
        return aerovia;
    }

    @Override
    public Map<String, Aerovia> buscarTodas(Collection<String> ids) {
        return ids.stream()
                .filter(dados::containsKey)
                .map(dados::get)
                .collect(Collectors.toMap(Aerovia::id, Function.identity()));
    }
}
