package br.com.planosdevoo.adapters.out.persistence;

import br.com.planosdevoo.adapters.out.persistence.entity.AeronaveEntity;
import br.com.planosdevoo.adapters.out.persistence.jpa.AeronaveJpaRepository;
import br.com.planosdevoo.application.port.out.AeronaveRepository;
import br.com.planosdevoo.domain.frota.Aeronave;
import br.com.planosdevoo.domain.frota.AeronaveComercialCarga;
import br.com.planosdevoo.domain.frota.AeronaveComercialPassageiros;
import br.com.planosdevoo.domain.frota.AeronaveParticular;
import br.com.planosdevoo.domain.frota.CategoriaAeronave;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Mapeia a hierarquia de aeronaves para a tabela única. Uma nova categoria exige um novo caso
 * em cada direção do mapeamento (e colunas próprias, se houver atributos novos).
 */
@Component
class AeronavePersistenceAdapter implements AeronaveRepository {

    private final AeronaveJpaRepository jpa;

    AeronavePersistenceAdapter(AeronaveJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public List<Aeronave> listar() {
        return jpa.findAll(Sort.by("prefixo")).stream().map(AeronavePersistenceAdapter::paraDominio).toList();
    }

    @Override
    public Optional<Aeronave> buscar(String prefixo) {
        return jpa.findById(prefixo).map(AeronavePersistenceAdapter::paraDominio);
    }

    @Override
    public boolean existe(String prefixo) {
        return jpa.existsById(prefixo);
    }

    @Override
    public Aeronave salvar(Aeronave aeronave) {
        return paraDominio(jpa.save(paraEntidade(aeronave)));
    }

    private static AeronaveEntity paraEntidade(Aeronave a) {
        String categoria = a.categoria().name();
        return switch (a) {
            case AeronaveParticular p -> new AeronaveEntity(p.prefixo(), categoria, p.velocidadeCruzeiroKmh(),
                    p.autonomiaKm(), p.empresaManutencao(), null, null, null);
            case AeronaveComercialPassageiros p -> new AeronaveEntity(p.prefixo(), categoria, p.velocidadeCruzeiroKmh(),
                    p.autonomiaKm(), null, p.companhiaAerea(), p.capacidadePassageiros(), null);
            case AeronaveComercialCarga c -> new AeronaveEntity(c.prefixo(), categoria, c.velocidadeCruzeiroKmh(),
                    c.autonomiaKm(), null, c.companhiaAerea(), null, c.capacidadeToneladas());
            default -> throw new IllegalArgumentException("Categoria sem mapeamento de persistência: " + categoria);
        };
    }

    private static Aeronave paraDominio(AeronaveEntity e) {
        return switch (CategoriaAeronave.valueOf(e.getCategoria())) {
            case PARTICULAR -> new AeronaveParticular(e.getPrefixo(), e.getVelocidadeCruzeiroKmh(), e.getAutonomiaKm(),
                    e.getEmpresaManutencao());
            case COMERCIAL_PASSAGEIROS -> new AeronaveComercialPassageiros(e.getPrefixo(), e.getVelocidadeCruzeiroKmh(),
                    e.getAutonomiaKm(), e.getCompanhiaAerea(), e.getCapacidadePassageiros());
            case COMERCIAL_CARGA -> new AeronaveComercialCarga(e.getPrefixo(), e.getVelocidadeCruzeiroKmh(),
                    e.getAutonomiaKm(), e.getCompanhiaAerea(), e.getCapacidadeToneladas());
        };
    }
}
