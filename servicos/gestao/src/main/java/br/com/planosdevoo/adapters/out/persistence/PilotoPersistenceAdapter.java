package br.com.planosdevoo.adapters.out.persistence;

import br.com.planosdevoo.adapters.out.persistence.entity.PilotoEntity;
import br.com.planosdevoo.adapters.out.persistence.jpa.PilotoJpaRepository;
import br.com.planosdevoo.application.port.out.PilotoRepository;
import br.com.planosdevoo.domain.frota.Piloto;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
class PilotoPersistenceAdapter implements PilotoRepository {

    private final PilotoJpaRepository jpa;

    PilotoPersistenceAdapter(PilotoJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public List<Piloto> listar() {
        return jpa.findAll(Sort.by("id")).stream().map(PilotoPersistenceAdapter::paraDominio).toList();
    }

    @Override
    public Optional<Piloto> buscar(long id) {
        return jpa.findById(id).map(PilotoPersistenceAdapter::paraDominio);
    }

    @Override
    public Piloto salvar(Piloto p) {
        return paraDominio(jpa.save(new PilotoEntity(p.id(), p.nome())));
    }

    private static Piloto paraDominio(PilotoEntity e) {
        return new Piloto(e.getId(), e.getNome());
    }
}
