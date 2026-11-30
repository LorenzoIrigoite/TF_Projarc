package br.com.planosdevoo.adapters.out.http;

import br.com.planosdevoo.application.CadastroIndisponivelException;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CadastroRedeHttpAdapterTest {

    private MockWebServer servidor;
    private CadastroAeroportoHttpAdapter aeroportos;

    @BeforeEach
    void iniciar() throws IOException {
        servidor = new MockWebServer();
        servidor.start();
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(3));
        RestClient cliente = RestClient.builder()
                .baseUrl(servidor.url("/").url().toString().replaceAll("/$", ""))
                .requestFactory(factory)
                .build();
        aeroportos = new CadastroAeroportoHttpAdapter(cliente);
    }

    @AfterEach
    void encerrar() throws IOException {
        servidor.shutdown();
    }

    @Test
    void busca404NaoConfundeComCadastroIndisponivel() {
        servidor.enqueue(new MockResponse().setResponseCode(404)
                .setHeader("Content-Type", "application/problem+json")
                .setBody("{\"codigo\":\"RECURSO_NAO_ENCONTRADO\"}"));

        assertThat(aeroportos.buscar("ZZZ")).isEmpty();
    }

    @Test
    void cadastroIndisponivelQuandoHttp500() {
        servidor.enqueue(new MockResponse().setResponseCode(500).setBody("erro"));

        assertThatThrownBy(() -> aeroportos.listar())
                .isInstanceOf(CadastroIndisponivelException.class)
                .hasMessage(CadastroHttpSupport.MENSAGEM_INDISPONIVEL);
    }

    @Test
    void cadastroIndisponivelQuandoConexaoRecusada() throws IOException {
        servidor.shutdown();

        assertThatThrownBy(() -> aeroportos.existe("POA"))
                .isInstanceOf(CadastroIndisponivelException.class);
    }

    @Test
    void cadastroIndisponivelQuandoEurekaNaoTemInstancia() {
        // Observado na demo com RestClient @LoadBalanced após cadastro-rede sair do registro.
        assertSemInstanciaVira503(new IllegalArgumentException("Service Instance cannot be null, serviceId: cadastro-rede"));
        assertSemInstanciaVira503(new IllegalStateException("No instances available for cadastro-rede"));
    }

    private static void assertSemInstanciaVira503(RuntimeException doLoadBalancer) {
        RestClient semInstancia = RestClient.builder()
                .baseUrl("http://cadastro-rede")
                .requestInterceptor((req, corpo, execucao) -> {
                    throw doLoadBalancer;
                })
                .build();
        CadastroAeroviaHttpAdapter aerovias = new CadastroAeroviaHttpAdapter(semInstancia);

        assertThatThrownBy(() -> aerovias.buscar("R1"))
                .isInstanceOf(CadastroIndisponivelException.class)
                .hasMessage(CadastroHttpSupport.MENSAGEM_INDISPONIVEL);
    }

    @Test
    void mapeiaJsonDeAeroporto() throws InterruptedException {
        servidor.enqueue(new MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody("""
                        {"codigo":"POA","nome":"Salgado Filho","quantidadeVagas":41}
                        """));

        assertThat(aeroportos.buscar("POA")).get().extracting("quantidadeVagas").isEqualTo(41);
        assertThat(servidor.takeRequest(1, TimeUnit.SECONDS).getPath()).isEqualTo("/api/aeroportos/POA");
    }
}
