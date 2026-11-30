package br.com.planosdevoo.adapters.out.http;

import br.com.planosdevoo.application.CadastroIndisponivelException;
import br.com.planosdevoo.application.RecursoDuplicadoException;
import br.com.planosdevoo.application.RecursoNaoEncontradoException;
import br.com.planosdevoo.domain.DadosInvalidosException;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient.RequestHeadersSpec.ConvertibleClientHttpResponse;
import org.springframework.web.client.RestClientException;

import java.io.IOException;
import java.util.function.Supplier;

final class CadastroHttpSupport {

    static final String MENSAGEM_INDISPONIVEL =
            "Cadastro da malha aérea indisponível; a operação não pode ser concluída";

    private CadastroHttpSupport() {
    }

    static boolean naoEncontrado(ConvertibleClientHttpResponse res) throws IOException {
        return res.getStatusCode().value() == HttpStatus.NOT_FOUND.value();
    }

    static void tratarEscrita(ConvertibleClientHttpResponse res, String recurso) throws IOException {
        int status = res.getStatusCode().value();
        if (status == HttpStatus.CONFLICT.value()) {
            throw new RecursoDuplicadoException(recurso + " já cadastrado");
        }
        if (status == HttpStatus.NOT_FOUND.value()) {
            throw new RecursoNaoEncontradoException(recurso + " referencia aeroporto inexistente no cadastro");
        }
        if (status == HttpStatus.BAD_REQUEST.value()) {
            throw new DadosInvalidosException("Cadastro recusou " + recurso);
        }
    }

    static <T> T exigirSucesso(ConvertibleClientHttpResponse res, Class<T> tipo) throws IOException {
        garantirSucesso(res);
        T corpo = res.bodyTo(tipo);
        if (corpo == null) {
            throw new CadastroIndisponivelException(MENSAGEM_INDISPONIVEL);
        }
        return corpo;
    }

    static <T> T exigirSucesso(ConvertibleClientHttpResponse res, ParameterizedTypeReference<T> tipo)
            throws IOException {
        garantirSucesso(res);
        T corpo = res.bodyTo(tipo);
        if (corpo == null) {
            throw new CadastroIndisponivelException(MENSAGEM_INDISPONIVEL);
        }
        return corpo;
    }

    static void garantirSucesso(ConvertibleClientHttpResponse res) throws IOException {
        if (res.getStatusCode().isError()) {
            throw new CadastroIndisponivelException(MENSAGEM_INDISPONIVEL);
        }
    }

    static <T> T chamar(Supplier<T> acao) {
        try {
            return acao.get();
        } catch (CadastroIndisponivelException | RecursoDuplicadoException | RecursoNaoEncontradoException
                 | DadosInvalidosException e) {
            throw e;
        } catch (ResourceAccessException e) {
            throw new CadastroIndisponivelException(MENSAGEM_INDISPONIVEL, e);
        } catch (RestClientException e) {
            throw new CadastroIndisponivelException(MENSAGEM_INDISPONIVEL, e);
        } catch (IllegalArgumentException | IllegalStateException e) {
            // LoadBalancer sem instância de cadastro-rede no Eureka: o interceptor lança
            // IllegalArgumentException ("Service Instance cannot be null") ou IllegalStateException
            // ("No instances available"), não RestClientException. O domínio só lança DadosInvalidosException.
            throw new CadastroIndisponivelException(MENSAGEM_INDISPONIVEL, e);
        }
    }
}
