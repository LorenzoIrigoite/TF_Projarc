package br.com.planosdevoo.adapters.out.persistence;

import br.com.planosdevoo.adapters.out.persistence.entity.AeroviaEntity;
import br.com.planosdevoo.adapters.out.persistence.jpa.AeroviaJpaRepository;
import br.com.planosdevoo.application.port.out.AeroviaRepository;
import br.com.planosdevoo.domain.rede.Aerovia;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
class AeroviaPersistenceAdapter implements AeroviaRepository {

    private final AeroviaJpaRepository jpa;

    AeroviaPersistenceAdapter(AeroviaJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public List<Aerovia> listar() {
        return jpa.findAll(Sort.by("id")).stream().map(AeroviaPersistenceAdapter::paraDominio).toList();
    }

    @Override
    public Optional<Aerovia> buscar(String id) {
        return jpa.findById(id).map(AeroviaPersistenceAdapter::paraDominio);
    }

    @Override
    public boolean existe(String id) {
        return jpa.existsById(id);
    }

    @Override
    public Aerovia salvar(Aerovia a) {
        return paraDominio(jpa.save(new AeroviaEntity(a.id(), a.origem(), a.destino(), a.distanciaKm())));
    }

    @Override
    public Map<String, Aerovia> buscarTodas(Collection<String> ids) {
        return jpa.findAllById(ids).stream().map(AeroviaPersistenceAdapter::paraDominio)
                .collect(Collectors.toMap(Aerovia::id, Function.identity()));
    }

    private static Aerovia paraDominio(AeroviaEntity e) {
        return new Aerovia(e.getId(), e.getOrigem(), e.getDestino(), e.getDistanciaKm());
    }
}
