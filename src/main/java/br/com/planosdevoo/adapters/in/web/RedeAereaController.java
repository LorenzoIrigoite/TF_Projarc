package br.com.planosdevoo.adapters.in.web;

import br.com.planosdevoo.adapters.in.web.dto.AeroportoDto;
import br.com.planosdevoo.adapters.in.web.dto.AeroviaDto;
import br.com.planosdevoo.application.service.RedeAereaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api")
@Tag(name = "Rede aérea", description = "Aeroportos e aerovias. Aerovias não podem ser alteradas nem excluídas.")
public class RedeAereaController {

    private final RedeAereaService rede;

    public RedeAereaController(RedeAereaService rede) {
        this.rede = rede;
    }

    @GetMapping("/aeroportos")
    @Operation(summary = "Lista os aeroportos")
    public List<AeroportoDto> listarAeroportos() {
        return rede.listarAeroportos().stream().map(AeroportoDto::de).toList();
    }

    @GetMapping("/aeroportos/{codigo}")
    @Operation(summary = "Consulta um aeroporto pelo código")
    public AeroportoDto buscarAeroporto(@PathVariable String codigo) {
        return AeroportoDto.de(rede.buscarAeroporto(codigo));
    }

    @PostMapping("/aeroportos")
    @Operation(summary = "Cadastra um aeroporto", description = "409 se o código já existir.")
    public ResponseEntity<AeroportoDto> cadastrarAeroporto(@Valid @RequestBody AeroportoDto dto) {
        AeroportoDto criado = AeroportoDto.de(rede.cadastrarAeroporto(dto.paraDominio()));
        return ResponseEntity.created(URI.create("/api/aeroportos/" + criado.codigo())).body(criado);
    }

    @GetMapping("/aerovias")
    @Operation(summary = "Lista as aerovias", description = "Filtros opcionais por aeroporto de origem e/ou destino.")
    public List<AeroviaDto> listarAerovias(@RequestParam(required = false) String origem,
                                           @RequestParam(required = false) String destino) {
        return rede.listarAerovias(origem, destino).stream().map(AeroviaDto::de).toList();
    }

    @GetMapping("/aerovias/{id}")
    @Operation(summary = "Consulta uma aerovia")
    public AeroviaDto buscarAerovia(@PathVariable String id) {
        return AeroviaDto.de(rede.buscarAerovia(id));
    }

    @PostMapping("/aerovias")
    @Operation(summary = "Cadastra uma aerovia (ligação orientada)",
            description = "409 se o identificador já existir: aerovias cadastradas nunca são substituídas.")
    public ResponseEntity<AeroviaDto> cadastrarAerovia(@Valid @RequestBody AeroviaDto dto) {
        AeroviaDto criada = AeroviaDto.de(rede.cadastrarAerovia(dto.paraDominio()));
        return ResponseEntity.created(URI.create("/api/aerovias/" + criada.id())).body(criada);
    }
}
