package br.com.planosdevoo.adapters.out.http;

import br.com.planosdevoo.adapters.out.http.dto.CadastroAeroviaJson;
import br.com.planosdevoo.application.port.out.AeroviaRepository;
import br.com.planosdevoo.domain.rede.Aerovia;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@ConditionalOnProperty(name = "app.cadastro.http.enabled", havingValue = "true", matchIfMissing = true)
class CadastroAeroviaHttpAdapter implements AeroviaRepository {

    private static final ParameterizedTypeReference<List<CadastroAeroviaJson>> LISTA =
            new ParameterizedTypeReference<>() {};

    private final RestClient cadastro;

    CadastroAeroviaHttpAdapter(@Qualifier("cadastroRestClient") RestClient cadastroRestClient) {
        this.cadastro = cadastroRestClient;
    }

    @Override
    public List<Aerovia> listar() {
        return CadastroHttpSupport.chamar(() -> cadastro.get().uri("/api/aerovias").exchange((req, res) ->
                CadastroHttpSupport.exigirSucesso(res, LISTA).stream().map(CadastroAeroviaJson::paraDominio).toList()));
    }

    @Override
    public Optional<Aerovia> buscar(String id) {
        return CadastroHttpSupport.chamar(() -> cadastro.get().uri("/api/aerovias/{id}", id).exchange((req, res) -> {
            if (CadastroHttpSupport.naoEncontrado(res)) {
                return Optional.empty();
            }
            return Optional.of(CadastroHttpSupport.exigirSucesso(res, CadastroAeroviaJson.class).paraDominio());
        }));
    }

    @Override
    public boolean existe(String id) {
        return buscar(id).isPresent();
    }

    @Override
    public Aerovia salvar(Aerovia aerovia) {
        return CadastroHttpSupport.chamar(() -> cadastro.post().uri("/api/aerovias")
                .contentType(MediaType.APPLICATION_JSON)
                .body(CadastroAeroviaJson.de(aerovia))
                .exchange((req, res) -> {
                    CadastroHttpSupport.tratarEscrita(res, "Aerovia " + aerovia.id());
                    return CadastroHttpSupport.exigirSucesso(res, CadastroAeroviaJson.class).paraDominio();
                }));
    }

    @Override
    public Map<String, Aerovia> buscarTodas(Collection<String> ids) {
        if (ids == null || ids.isEmpty()) {
            return Map.of();
        }
        return listar().stream()
                .filter(a -> ids.contains(a.id()))
                .collect(Collectors.toMap(Aerovia::id, Function.identity()));
    }
}
