package br.com.planosdevoo.adapters.in.web;

import br.com.planosdevoo.adapters.in.web.dto.AeronaveRequest;
import br.com.planosdevoo.adapters.in.web.dto.AeronaveResponse;
import br.com.planosdevoo.adapters.in.web.dto.PilotoDto;
import br.com.planosdevoo.application.service.FrotaService;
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
@RequestMapping("/api")
@Tag(name = "Pilotos e aeronaves")
public class FrotaController {

    private final FrotaService frota;

    public FrotaController(FrotaService frota) {
        this.frota = frota;
    }

    @GetMapping("/pilotos")
    @Operation(summary = "Lista os pilotos")
    public List<PilotoDto> listarPilotos() {
        return frota.listarPilotos().stream().map(PilotoDto::de).toList();
    }

    @GetMapping("/pilotos/{id}")
    @Operation(summary = "Consulta um piloto")
    public PilotoDto buscarPiloto(@PathVariable long id) {
        return PilotoDto.de(frota.buscarPiloto(id));
    }

    @PostMapping("/pilotos")
    @Operation(summary = "Cadastra um piloto", description = "O identificador é gerado pelo sistema.")
    public ResponseEntity<PilotoDto> cadastrarPiloto(@Valid @RequestBody PilotoDto dto) {
        PilotoDto criado = PilotoDto.de(frota.cadastrarPiloto(dto.nome()));
        return ResponseEntity.created(URI.create("/api/pilotos/" + criado.id())).body(criado);
    }

    @GetMapping("/aeronaves")
    @Operation(summary = "Lista as aeronaves de todas as categorias")
    public List<AeronaveResponse> listarAeronaves() {
        return frota.listarAeronaves().stream().map(AeronaveResponse::de).toList();
    }

    @GetMapping("/aeronaves/{prefixo}")
    @Operation(summary = "Consulta uma aeronave pelo prefixo")
    public AeronaveResponse buscarAeronave(@PathVariable String prefixo) {
        return AeronaveResponse.de(frota.buscarAeronave(prefixo));
    }

    @PostMapping("/aeronaves")
    @Operation(summary = "Cadastra uma aeronave",
            description = "O campo 'categoria' (PARTICULAR, COMERCIAL_PASSAGEIROS, COMERCIAL_CARGA) define os demais atributos.")
    public ResponseEntity<AeronaveResponse> cadastrarAeronave(@Valid @RequestBody AeronaveRequest request) {
        AeronaveResponse criada = AeronaveResponse.de(frota.cadastrarAeronave(request.paraDominio()));
        return ResponseEntity.created(URI.create("/api/aeronaves/" + criada.prefixo())).body(criada);
    }
}
