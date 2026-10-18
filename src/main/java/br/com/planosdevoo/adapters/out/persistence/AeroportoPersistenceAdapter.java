package br.com.planosdevoo.adapters.out.persistence;

import br.com.planosdevoo.adapters.out.persistence.entity.AeroportoEntity;
import br.com.planosdevoo.adapters.out.persistence.jpa.AeroportoJpaRepository;
import br.com.planosdevoo.application.port.out.AeroportoRepository;
import br.com.planosdevoo.domain.rede.Aeroporto;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
class AeroportoPersistenceAdapter implements AeroportoRepository {

    private final AeroportoJpaRepository jpa;

    AeroportoPersistenceAdapter(AeroportoJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public List<Aeroporto> listar() {
        return jpa.findAll(Sort.by("codigo")).stream().map(AeroportoPersistenceAdapter::paraDominio).toList();
    }

    @Override
    public Optional<Aeroporto> buscar(String codigo) {
        return jpa.findById(codigo).map(AeroportoPersistenceAdapter::paraDominio);
    }

    @Override
    public boolean existe(String codigo) {
        return jpa.existsById(codigo);
    }

    @Override
    public Aeroporto salvar(Aeroporto a) {
        return paraDominio(jpa.save(new AeroportoEntity(a.codigo(), a.nome(), a.quantidadeVagas())));
    }

    private static Aeroporto paraDominio(AeroportoEntity e) {
        return new Aeroporto(e.getCodigo(), e.getNome(), e.getQuantidadeVagas());
    }
}
