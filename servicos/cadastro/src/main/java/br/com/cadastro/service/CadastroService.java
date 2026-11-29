package br.com.cadastro.service;

import br.com.cadastro.model.Aeroporto;
import br.com.cadastro.model.Aerovia;
import br.com.cadastro.persistence.AeroportoEntity;
import br.com.cadastro.persistence.AeroportoJpaRepository;
import br.com.cadastro.persistence.AeroviaEntity;
import br.com.cadastro.persistence.AeroviaJpaRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CadastroService {

    private final AeroportoJpaRepository aeroportos;
    private final AeroviaJpaRepository aerovias;

    public CadastroService(AeroportoJpaRepository aeroportos, AeroviaJpaRepository aerovias) {
        this.aeroportos = aeroportos;
        this.aerovias = aerovias;
    }

    public List<Aeroporto> listarAeroportos() {
        return aeroportos.findAll(Sort.by("codigo")).stream().map(CadastroService::paraDominio).toList();
    }

    public Aeroporto buscarAeroporto(String codigo) {
        return aeroportos.findById(codigo)
                .map(CadastroService::paraDominio)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Aeroporto " + codigo + " não encontrado"));
    }

    public List<String> listarVagas(String codigo) {
        Aeroporto aeroporto = buscarAeroporto(codigo);
        return java.util.stream.IntStream.rangeClosed(1, aeroporto.quantidadeVagas())
                .mapToObj(aeroporto::rotuloVaga)
                .toList();
    }

    @Transactional
    public Aeroporto cadastrarAeroporto(Aeroporto aeroporto) {
        if (aeroportos.existsById(aeroporto.codigo())) {
            throw new RecursoDuplicadoException("Aeroporto " + aeroporto.codigo() + " já cadastrado");
        }
        return paraDominio(aeroportos.save(
                new AeroportoEntity(aeroporto.codigo(), aeroporto.nome(), aeroporto.quantidadeVagas())));
    }

    public List<Aerovia> listarAerovias(String origem, String destino) {
        List<AeroviaEntity> encontrados;
        if (origem != null && destino != null) {
            encontrados = aerovias.findByOrigemAndDestinoOrderById(origem, destino);
        } else if (origem != null) {
            encontrados = aerovias.findByOrigemOrderById(origem);
        } else if (destino != null) {
            encontrados = aerovias.findByDestinoOrderById(destino);
        } else {
            encontrados = aerovias.findAll(Sort.by("id"));
        }
        return encontrados.stream().map(CadastroService::paraDominio).toList();
    }

    public Aerovia buscarAerovia(String id) {
        return aerovias.findById(id)
                .map(CadastroService::paraDominio)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Aerovia " + id + " não encontrada"));
    }

    @Transactional
    public Aerovia cadastrarAerovia(Aerovia aerovia) {
        if (aerovias.existsById(aerovia.id())) {
            throw new RecursoDuplicadoException("Aerovia " + aerovia.id()
                    + " já cadastrada; aerovias não podem ser alteradas, cadastre uma nova com outro identificador");
        }
        buscarAeroporto(aerovia.origem());
        buscarAeroporto(aerovia.destino());
        return paraDominio(aerovias.save(
                new AeroviaEntity(aerovia.id(), aerovia.origem(), aerovia.destino(), aerovia.distanciaKm())));
    }

    private static Aeroporto paraDominio(AeroportoEntity e) {
        return new Aeroporto(e.getCodigo(), e.getNome(), e.getQuantidadeVagas());
    }

    private static Aerovia paraDominio(AeroviaEntity e) {
        return new Aerovia(e.getId(), e.getOrigem(), e.getDestino(), e.getDistanciaKm());
    }
}
