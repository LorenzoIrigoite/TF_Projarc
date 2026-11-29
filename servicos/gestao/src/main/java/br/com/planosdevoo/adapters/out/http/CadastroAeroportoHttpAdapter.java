package br.com.planosdevoo.adapters.out.http;

import br.com.planosdevoo.adapters.out.http.dto.CadastroAeroportoJson;
import br.com.planosdevoo.application.port.out.AeroportoRepository;
import br.com.planosdevoo.domain.rede.Aeroporto;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Optional;

@Component
@ConditionalOnProperty(name = "app.cadastro.http.enabled", havingValue = "true", matchIfMissing = true)
class CadastroAeroportoHttpAdapter implements AeroportoRepository {

    private static final ParameterizedTypeReference<List<CadastroAeroportoJson>> LISTA =
            new ParameterizedTypeReference<>() {};

    private final RestClient cadastro;

    CadastroAeroportoHttpAdapter(@Qualifier("cadastroRestClient") RestClient cadastroRestClient) {
        this.cadastro = cadastroRestClient;
    }

    @Override
    public List<Aeroporto> listar() {
        return CadastroHttpSupport.chamar(() -> cadastro.get().uri("/api/aeroportos").exchange((req, res) ->
                CadastroHttpSupport.exigirSucesso(res, LISTA).stream().map(CadastroAeroportoJson::paraDominio).toList()));
    }

    @Override
    public Optional<Aeroporto> buscar(String codigo) {
        return CadastroHttpSupport.chamar(() -> cadastro.get().uri("/api/aeroportos/{codigo}", codigo)
                .exchange((req, res) -> {
                    if (CadastroHttpSupport.naoEncontrado(res)) {
                        return Optional.empty();
                    }
                    return Optional.of(CadastroHttpSupport.exigirSucesso(res, CadastroAeroportoJson.class).paraDominio());
                }));
    }

    @Override
    public boolean existe(String codigo) {
        return buscar(codigo).isPresent();
    }

    @Override
    public Aeroporto salvar(Aeroporto aeroporto) {
        return CadastroHttpSupport.chamar(() -> cadastro.post().uri("/api/aeroportos")
                .contentType(MediaType.APPLICATION_JSON)
                .body(CadastroAeroportoJson.de(aeroporto))
                .exchange((req, res) -> {
                    CadastroHttpSupport.tratarEscrita(res, "Aeroporto " + aeroporto.codigo());
                    return CadastroHttpSupport.exigirSucesso(res, CadastroAeroportoJson.class).paraDominio();
                }));
    }
}
