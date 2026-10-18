package br.com.planosdevoo.application.service;

import br.com.planosdevoo.application.RecursoDuplicadoException;
import br.com.planosdevoo.application.RecursoNaoEncontradoException;
import br.com.planosdevoo.application.port.out.AeronaveRepository;
import br.com.planosdevoo.application.port.out.PilotoRepository;
import br.com.planosdevoo.domain.frota.Aeronave;
import br.com.planosdevoo.domain.frota.Piloto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Consulta e cadastro de pilotos e aeronaves. */
@Service
public class FrotaService {

    private final PilotoRepository pilotos;
    private final AeronaveRepository aeronaves;

    public FrotaService(PilotoRepository pilotos, AeronaveRepository aeronaves) {
        this.pilotos = pilotos;
        this.aeronaves = aeronaves;
    }

    public List<Piloto> listarPilotos() {
        return pilotos.listar();
    }

    public Piloto buscarPiloto(long id) {
        return pilotos.buscar(id).orElseThrow(() -> new RecursoNaoEncontradoException("Piloto " + id + " não encontrado"));
    }

    @Transactional
    public Piloto cadastrarPiloto(String nome) {
        return pilotos.salvar(new Piloto(null, nome));
    }

    public List<Aeronave> listarAeronaves() {
        return aeronaves.listar();
    }

    public Aeronave buscarAeronave(String prefixo) {
        return aeronaves.buscar(prefixo)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Aeronave " + prefixo + " não encontrada"));
    }

    @Transactional
    public Aeronave cadastrarAeronave(Aeronave aeronave) {
        if (aeronaves.existe(aeronave.prefixo())) {
            throw new RecursoDuplicadoException("Aeronave " + aeronave.prefixo() + " já cadastrada");
        }
        return aeronaves.salvar(aeronave);
    }
}
