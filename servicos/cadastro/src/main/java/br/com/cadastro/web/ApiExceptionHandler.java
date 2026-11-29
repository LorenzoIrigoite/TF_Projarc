package br.com.cadastro.web;

import br.com.cadastro.model.DadosInvalidosException;
import br.com.cadastro.service.RecursoDuplicadoException;
import br.com.cadastro.service.RecursoNaoEncontradoException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.lang.NonNull;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.LinkedHashMap;
import java.util.Map;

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

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail conflitoIntegridade(DataIntegrityViolationException e) {
        LOG.warn("Violação de integridade", e);
        return problema(HttpStatus.CONFLICT, "Recurso já cadastrado", "RECURSO_DUPLICADO",
                "O identificador já existe ou viola uma restrição do cadastro");
    }

    @ExceptionHandler(DadosInvalidosException.class)
    ProblemDetail dadosInvalidos(DadosInvalidosException e) {
        return problema(HttpStatus.BAD_REQUEST, "Dados inválidos", "DADOS_INVALIDOS", e.getMessage());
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
                p.setDetail("Corpo da requisição inválido: JSON malformado ou valor desconhecido");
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
