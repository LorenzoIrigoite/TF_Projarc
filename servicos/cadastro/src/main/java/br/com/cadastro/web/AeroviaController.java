package br.com.cadastro.web;

import br.com.cadastro.service.CadastroService;
import br.com.cadastro.web.dto.AeroviaDto;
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
@RequestMapping("/api/aerovias")
@Tag(name = "Aerovias", description = "Ligação orientada. Sem PUT/DELETE: aerovias são imutáveis.")
public class AeroviaController {

    private final CadastroService cadastro;

    public AeroviaController(CadastroService cadastro) {
        this.cadastro = cadastro;
    }

    @GetMapping
    @Operation(summary = "Lista as aerovias", description = "Filtros opcionais origem e/ou destino.")
    public List<AeroviaDto> listar(@RequestParam(required = false) String origem,
                                   @RequestParam(required = false) String destino) {
        return cadastro.listarAerovias(origem, destino).stream().map(AeroviaDto::de).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulta uma aerovia")
    public AeroviaDto buscar(@PathVariable String id) {
        return AeroviaDto.de(cadastro.buscarAerovia(id));
    }

    @PostMapping
    @Operation(summary = "Cadastra uma aerovia",
            description = "409 se o identificador já existir; 404 se origem ou destino não existirem.")
    public ResponseEntity<AeroviaDto> cadastrar(@Valid @RequestBody AeroviaDto dto) {
        AeroviaDto criada = AeroviaDto.de(cadastro.cadastrarAerovia(dto.paraDominio()));
        return ResponseEntity.created(URI.create("/api/aerovias/" + criada.id())).body(criada);
    }
}
