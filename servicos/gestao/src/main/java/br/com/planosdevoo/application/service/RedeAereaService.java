package br.com.planosdevoo.application.service;

import br.com.planosdevoo.application.RecursoDuplicadoException;
import br.com.planosdevoo.application.RecursoNaoEncontradoException;
import br.com.planosdevoo.application.port.out.AeroportoRepository;
import br.com.planosdevoo.application.port.out.AeroviaRepository;
import br.com.planosdevoo.domain.rede.Aeroporto;
import br.com.planosdevoo.domain.rede.Aerovia;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Consulta da malha (existência e dados para ocupação/validação).
 * Cadastro HTTP da malha não é mais exposto pela gestão; a escrita via portas só existe para
 * testes em memória ou, em runtime, POST no {@code cadastro-rede}.
 */
@Service
public class RedeAereaService {

    private final AeroportoRepository aeroportos;
    private final AeroviaRepository aerovias;

    public RedeAereaService(AeroportoRepository aeroportos, AeroviaRepository aerovias) {
        this.aeroportos = aeroportos;
        this.aerovias = aerovias;
    }

    public List<Aeroporto> listarAeroportos() {
        return aeroportos.listar();
    }

    public Aeroporto buscarAeroporto(String codigo) {
        return aeroportos.buscar(codigo)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Aeroporto " + codigo + " não encontrado"));
    }

    @Transactional
    public Aeroporto cadastrarAeroporto(Aeroporto aeroporto) {
        if (aeroportos.existe(aeroporto.codigo())) {
            throw new RecursoDuplicadoException("Aeroporto " + aeroporto.codigo() + " já cadastrado");
        }
        return aeroportos.salvar(aeroporto);
    }

    /** @param origem  filtro opcional (nulo = todos)
     *  @param destino filtro opcional (nulo = todos) */
    public List<Aerovia> listarAerovias(String origem, String destino) {
        return aerovias.listar().stream()
                .filter(a -> origem == null || a.origem().equals(origem))
                .filter(a -> destino == null || a.destino().equals(destino))
                .toList();
    }

    public Aerovia buscarAerovia(String id) {
        return aerovias.buscar(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Aerovia " + id + " não encontrada"));
    }

    @Transactional
    public Aerovia cadastrarAerovia(Aerovia aerovia) {
        if (aerovias.existe(aerovia.id())) {
            throw new RecursoDuplicadoException("Aerovia " + aerovia.id()
                    + " já cadastrada; aerovias não podem ser alteradas, cadastre uma nova com outro identificador");
        }
        buscarAeroporto(aerovia.origem());
        buscarAeroporto(aerovia.destino());
        return aerovias.salvar(aerovia);
    }
}
