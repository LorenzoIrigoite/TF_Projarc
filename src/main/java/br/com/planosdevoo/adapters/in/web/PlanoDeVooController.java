package br.com.planosdevoo.adapters.in.web;

import br.com.planosdevoo.adapters.in.web.dto.PercursoRequest;
import br.com.planosdevoo.adapters.in.web.dto.PlanoRequest;
import br.com.planosdevoo.adapters.in.web.dto.PlanoResponse;
import br.com.planosdevoo.adapters.in.web.dto.ReservasResponse;
import br.com.planosdevoo.adapters.in.web.dto.TrechoRequest;
import br.com.planosdevoo.adapters.in.web.dto.ValidacaoResponse;
import br.com.planosdevoo.application.service.PlanoDeVooService;
import br.com.planosdevoo.domain.plano.SituacaoPlano;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.Optional;

/**
 * Planos de voo. As transições de situação são sub-recursos de ação (validacao, aprovacao,
 * cancelamento, abandono) acionados por POST.
 */
@RestController
@RequestMapping("/api/planos")
@Tag(name = "Planos de voo", description = "Criação, percurso, validação, aprovação, cancelamento e abandono")
public class PlanoDeVooController {

    private final PlanoDeVooService servico;

    public PlanoDeVooController(PlanoDeVooService servico) {
        this.servico = servico;
    }

    @PostMapping
    @Operation(summary = "Cria um plano (nasce EM_EDICAO, sem percurso)")
    public ResponseEntity<PlanoResponse> criar(@Valid @RequestBody PlanoRequest request) {
        PlanoResponse criado = PlanoResponse.de(servico.criar(request.paraComando()));
        return ResponseEntity.created(URI.create("/api/planos/" + criado.id())).body(criado);
    }

    @GetMapping
    @Operation(summary = "Lista planos, opcionalmente por situação",
            description = "Situações: EM_EDICAO, APROVADO, CANCELADO, ABANDONADO.")
    public List<PlanoResponse> listar(@RequestParam(required = false) SituacaoPlano situacao) {
        return servico.listar(Optional.ofNullable(situacao)).stream().map(PlanoResponse::de).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulta um plano, com os horários calculados de cada trecho")
    public PlanoResponse buscar(@PathVariable long id) {
        return PlanoResponse.de(servico.buscar(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Altera piloto, aeronave, origem, destino e partida (somente EM_EDICAO)")
    public PlanoResponse alterar(@PathVariable long id, @Valid @RequestBody PlanoRequest request) {
        return PlanoResponse.de(servico.alterarDados(id, request.paraComando()));
    }

    @PutMapping("/{id}/trechos")
    @Operation(summary = "Define (substitui) todo o percurso (somente EM_EDICAO)")
    public PlanoResponse definirPercurso(@PathVariable long id, @Valid @RequestBody PercursoRequest request) {
        return PlanoResponse.de(servico.definirPercurso(id,
                request.trechos().stream().map(TrechoRequest::paraComando).toList()));
    }

    @PostMapping("/{id}/trechos")
    @Operation(summary = "Acrescenta um trecho ao final do percurso (somente EM_EDICAO)")
    public PlanoResponse adicionarTrecho(@PathVariable long id, @Valid @RequestBody TrechoRequest request) {
        return PlanoResponse.de(servico.adicionarTrecho(id, request.paraComando()));
    }

    @PutMapping("/{id}/trechos/{ordem}")
    @Operation(summary = "Substitui o trecho de ordem informada (1..n) (somente EM_EDICAO)")
    public PlanoResponse substituirTrecho(@PathVariable long id, @PathVariable int ordem,
                                          @Valid @RequestBody TrechoRequest request) {
        return PlanoResponse.de(servico.substituirTrecho(id, ordem, request.paraComando()));
    }

    @DeleteMapping("/{id}/trechos/{ordem}")
    @Operation(summary = "Remove o trecho de ordem informada (1..n) (somente EM_EDICAO)")
    public PlanoResponse removerTrecho(@PathVariable long id, @PathVariable int ordem) {
        return PlanoResponse.de(servico.removerTrecho(id, ordem));
    }

    @PostMapping("/{id}/validacao")
    @Operation(summary = "Valida o plano com a disponibilidade atual",
            description = "Não altera a situação nem reserva recursos. Retorna 200 com 'valido' e a lista de violações.")
    public ValidacaoResponse validar(@PathVariable long id) {
        return ValidacaoResponse.de(servico.validar(id));
    }

    @PostMapping("/{id}/aprovacao")
    @Operation(summary = "Aprova o plano e efetiva todas as reservas",
            description = "Revalida no momento da operação. 422 com as violações se alguma regra falhar; "
                    + "409 se um recurso for reservado concorrentemente. Em qualquer falha nenhuma reserva permanece.")
    public PlanoResponse aprovar(@PathVariable long id) {
        return PlanoResponse.de(servico.aprovar(id));
    }

    @PostMapping("/{id}/cancelamento")
    @Operation(summary = "Cancela um plano aprovado cuja partida ainda não ocorreu, liberando as reservas")
    public PlanoResponse cancelar(@PathVariable long id) {
        return PlanoResponse.de(servico.cancelar(id));
    }

    @PostMapping("/{id}/abandono")
    @Operation(summary = "Abandona um plano em edição")
    public PlanoResponse abandonar(@PathVariable long id) {
        return PlanoResponse.de(servico.abandonar(id));
    }

    @GetMapping("/{id}/reservas")
    @Operation(summary = "Reservas efetivadas pelo plano (vazias se não aprovado ou se cancelado)")
    public ReservasResponse reservas(@PathVariable long id) {
        return ReservasResponse.de(servico.reservas(id));
    }
}
