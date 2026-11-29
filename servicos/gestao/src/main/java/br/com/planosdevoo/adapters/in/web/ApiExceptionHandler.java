package br.com.planosdevoo.adapters.in.web;

import br.com.planosdevoo.application.CadastroIndisponivelException;
import br.com.planosdevoo.application.ConflitoReservaException;
import br.com.planosdevoo.application.PlanoReprovadoException;
import br.com.planosdevoo.application.RecursoDuplicadoException;
import br.com.planosdevoo.application.RecursoNaoEncontradoException;
import br.com.planosdevoo.domain.DadosInvalidosException;
import br.com.planosdevoo.domain.OperacaoNaoPermitidaException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Traduz exceções em respostas {@code application/problem+json} (RFC 7807) com a propriedade
 * {@code codigo}: 400 dados inválidos, 404 inexistente, 409 conflito de estado/recurso,
 * 422 plano reprovado, 503 cadastro da malha indisponível.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    ProblemDetail naoEncontrado(RecursoNaoEncontradoException e) {
        return problema(HttpStatus.NOT_FOUND, "Recurso não encontrado", "RECURSO_NAO_ENCONTRADO", e.getMessage());
    }

    @ExceptionHandler(RecursoDuplicadoException.class)
    ProblemDetail duplicado(RecursoDuplicadoException e) {
        return problema(HttpStatus.CONFLICT, "Recurso já cadastrado", "RECURSO_DUPLICADO", e.getMessage());
    }

    @ExceptionHandler(OperacaoNaoPermitidaException.class)
    ProblemDetail naoPermitida(OperacaoNaoPermitidaException e) {
        return problema(HttpStatus.CONFLICT, "Operação não permitida na situação atual", "OPERACAO_NAO_PERMITIDA",
                e.getMessage());
    }

    @ExceptionHandler(ConflitoReservaException.class)
    ProblemDetail conflitoReserva(ConflitoReservaException e) {
        return problema(HttpStatus.CONFLICT, "Conflito de reserva", "CONFLITO_RESERVA", e.getMessage());
    }

    @ExceptionHandler({DataIntegrityViolationException.class, PessimisticLockingFailureException.class})
    ProblemDetail conflitoConcorrente(RuntimeException e) {
        LOG.warn("Conflito de concorrência/integridade", e);
        return problema(HttpStatus.CONFLICT, "Conflito com outra operação", "CONFLITO_CONCORRENTE",
                "A operação conflitou com outra alteração simultânea; tente novamente");
    }

    @ExceptionHandler(PlanoReprovadoException.class)
    ProblemDetail reprovado(PlanoReprovadoException e) {
        ProblemDetail p = problema(HttpStatus.UNPROCESSABLE_ENTITY, "Plano reprovado", "PLANO_REPROVADO", e.getMessage());
        p.setProperty("violacoes", e.resultado().violacoes());
        return p;
    }

    @ExceptionHandler(DadosInvalidosException.class)
    ProblemDetail dadosInvalidos(DadosInvalidosException e) {
        return problema(HttpStatus.BAD_REQUEST, "Dados inválidos", "DADOS_INVALIDOS", e.getMessage());
    }

    @ExceptionHandler(CadastroIndisponivelException.class)
    ProblemDetail cadastroIndisponivel(CadastroIndisponivelException e) {
        return problema(HttpStatus.SERVICE_UNAVAILABLE, "Cadastro da malha aérea indisponível",
                "CADASTRO_INDISPONIVEL", e.getMessage());
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail inesperado(Exception e) {
        LOG.error("Erro inesperado", e);
        return problema(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno", "ERRO_INTERNO",
                "Erro inesperado ao processar a requisição");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(@NonNull MethodArgumentNotValidException e,
                                                                  @NonNull HttpHeaders headers,
                                                                  @NonNull HttpStatusCode status,
                                                                  @NonNull WebRequest request) {
        Map<String, String> erros = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors().forEach(f -> erros.putIfAbsent(f.getField(), f.getDefaultMessage()));
        ProblemDetail p = problema(HttpStatus.BAD_REQUEST, "Dados inválidos", "DADOS_INVALIDOS",
                "Um ou mais campos são inválidos");
        p.setProperty("erros", erros);
        return ResponseEntity.badRequest().body(p);
    }

    /**
     * Erros gerados pelo próprio Spring MVC (JSON malformado, parâmetro com tipo inválido ou ausente,
     * rota ou método inexistente) também recebem a propriedade {@code codigo}.
     */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(@NonNull Exception e, Object body,
                                                             @NonNull HttpHeaders headers,
                                                             @NonNull HttpStatusCode status,
                                                             @NonNull WebRequest request) {
        ResponseEntity<Object> resposta = super.handleExceptionInternal(e, body, headers, status, request);
        if (resposta != null && resposta.getBody() instanceof ProblemDetail p
                && (p.getProperties() == null || !p.getProperties().containsKey("codigo"))) {
            p.setProperty("codigo", switch (status.value()) {
                case 400 -> "DADOS_INVALIDOS";
                case 404 -> "RECURSO_NAO_ENCONTRADO";
                case 405 -> "METODO_NAO_SUPORTADO";
                case 415 -> "TIPO_DE_CONTEUDO_NAO_SUPORTADO";
                default -> "ERRO_REQUISICAO";
            });
            if (e instanceof HttpMessageNotReadableException) {
                p.setTitle("Dados inválidos");
                p.setDetail("Corpo da requisição inválido: JSON malformado, data/hora fora do formato ISO "
                        + "(ex.: 2026-12-01T08:00:00) ou valor desconhecido em campo de enumeração");
            } else if (e instanceof TypeMismatchException tm) {
                p.setTitle("Dados inválidos");
                p.setDetail("Valor inválido para o parâmetro '" + tm.getPropertyName() + "': " + tm.getValue());
            }
        }
        return resposta;
    }

    private static ProblemDetail problema(HttpStatus status, String titulo, String codigo, String detalhe) {
        ProblemDetail p = ProblemDetail.forStatusAndDetail(status, detalhe);
        p.setTitle(titulo);
        p.setProperty("codigo", codigo);
        return p;
    }
}
