package br.com.cadastro.web;

import br.com.cadastro.service.CadastroService;
import br.com.cadastro.web.dto.AeroportoDto;
import br.com.cadastro.web.dto.VagasResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/aeroportos")
@Tag(name = "Aeroportos")
public class AeroportoController {

    private final CadastroService cadastro;

    public AeroportoController(CadastroService cadastro) {
        this.cadastro = cadastro;
    }

    @GetMapping
    @Operation(summary = "Lista os aeroportos")
    public List<AeroportoDto> listar() {
        return cadastro.listarAeroportos().stream().map(AeroportoDto::de).toList();
    }

    @GetMapping("/{codigo}")
    @Operation(summary = "Consulta um aeroporto pelo código")
    public AeroportoDto buscar(@PathVariable String codigo) {
        return AeroportoDto.de(cadastro.buscarAeroporto(codigo));
    }

    @GetMapping("/{codigo}/vagas")
    @Operation(summary = "Lista as vagas cadastradas do aeroporto",
            description = "Rótulos no padrão PT1 (POA-01). Não inclui ocupação.")
    public VagasResponse vagas(@PathVariable String codigo) {
        var aeroporto = cadastro.buscarAeroporto(codigo);
        return new VagasResponse(aeroporto.codigo(), aeroporto.quantidadeVagas(), cadastro.listarVagas(codigo));
    }

    @PostMapping
    @Operation(summary = "Cadastra um aeroporto", description = "409 se o código já existir (não substitui).")
    public ResponseEntity<AeroportoDto> cadastrar(@Valid @RequestBody AeroportoDto dto) {
        AeroportoDto criado = AeroportoDto.de(cadastro.cadastrarAeroporto(dto.paraDominio()));
        return ResponseEntity.created(URI.create("/api/aeroportos/" + criado.codigo())).body(criado);
    }
}
