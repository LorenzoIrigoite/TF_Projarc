package br.com.planosdevoo.adapters.in.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "app.relogio.instante-fixo=2026-11-01T00:00:00")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegracaoTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private ResultActions postJson(String url, String corpo) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(corpo));
    }

    private ResultActions putJson(String url, String corpo) throws Exception {
        return mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON).content(corpo));
    }

    private long criarPlano(String aeronave, String origem, String destino, String partida) throws Exception {
        String resposta = postJson("/api/planos", """
                {"pilotoId": 1, "aeronave": "%s", "origem": "%s", "destino": "%s", "partida": "%s"}
                """.formatted(aeronave, origem, destino, partida))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/planos/")))
                .andReturn().getResponse().getContentAsString();
        JsonNode corpo = json.readTree(resposta);
        return corpo.get("id").asLong();
    }

    private static String percursoPoaCwb(String dia, int altitude, int vaga) {
        return """
                {"trechos": [
                  {"aeroviaId": "R1", "altitude": %d, "entrada": "%sT12:00", "passagem": "SOBREVOO"},
                  {"aeroviaId": "R4", "altitude": %d, "entrada": "%sT12:28", "passagem": "POUSO", "vaga": %d, "permanenciaMinutos": 60}
                ]}
                """.formatted(altitude, dia, altitude, dia, vaga);
    }

    @Test
    void consultaDaRedeAerea() throws Exception {
        mvc.perform(get("/api/aeroportos")).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].codigo", hasItems("POA", "FLN", "CWB", "GRU")));
        mvc.perform(get("/api/aerovias").param("origem", "POA")).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(get("/api/aerovias/R4")).andExpect(jsonPath("$.distanciaKm").value(245));
        mvc.perform(get("/api/aeronaves/PR-CRG")).andExpect(jsonPath("$.categoria").value("COMERCIAL_CARGA"))
                .andExpect(jsonPath("$.capacidadeToneladas").value(20));
    }

    @Test
    void cadastroDeAeroviaDuplicadaEhConflito() throws Exception {
        postJson("/api/aerovias", """
                {"id": "R1", "origem": "POA", "destino": "GRU", "distanciaKm": 1}
                """).andExpect(status().isConflict())
                .andExpect(header().string("Content-Type", containsString("application/problem+json")))
                .andExpect(jsonPath("$.codigo").value("RECURSO_DUPLICADO"));
    }

    @Test
    void cadastroDeAeroportoAeroviaPilotoEAeronave() throws Exception {
        postJson("/api/aeroportos", """
                {"codigo": "SDU", "nome": "Santos Dumont", "quantidadeVagas": 20}
                """).andExpect(status().isCreated());
        postJson("/api/aerovias", """
                {"id": "R20", "origem": "GRU", "destino": "SDU", "distanciaKm": 340}
                """).andExpect(status().isCreated()).andExpect(jsonPath("$.destino").value("SDU"));
        postJson("/api/pilotos", """
                {"nome": "Gabriela Nunes"}
                """).andExpect(status().isCreated()).andExpect(jsonPath("$.id").isNumber());
        postJson("/api/aeronaves", """
                {"categoria": "COMERCIAL_PASSAGEIROS", "prefixo": "PR-NOV", "velocidadeCruzeiroKmh": 820,
                 "autonomiaKm": 2800, "companhiaAerea": "Nova", "capacidadePassageiros": 150}
                """).andExpect(status().isCreated()).andExpect(jsonPath("$.categoria").value("COMERCIAL_PASSAGEIROS"));
    }

    @Test
    void cicloDoPlanoPelaApi() throws Exception {
        long id = criarPlano("PR-PAS", "POA", "CWB", "2027-04-01T12:00");
        putJson("/api/planos/" + id + "/trechos", percursoPoaCwb("2027-04-01", 30000, 2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trechos[1].chegada").value("2027-04-01T12:47:00"))
                .andExpect(jsonPath("$.trechos[1].vaga").value("CWB-02"));

        mvc.perform(post("/api/planos/" + id + "/validacao")).andExpect(status().isOk())
                .andExpect(jsonPath("$.valido").value(true));
        mvc.perform(get("/api/planos/" + id + "/reservas"))
                .andExpect(jsonPath("$.altitudes", hasSize(0)));

        mvc.perform(post("/api/planos/" + id + "/aprovacao")).andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("APROVADO"));
        mvc.perform(get("/api/planos/" + id + "/reservas"))
                .andExpect(jsonPath("$.altitudes", hasSize(2)))
                .andExpect(jsonPath("$.vagas", hasSize(2)));
        mvc.perform(get("/api/planos").param("situacao", "APROVADO")).andExpect(status().isOk());

        putJson("/api/planos/" + id + "/trechos", percursoPoaCwb("2027-04-01", 30000, 2))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("OPERACAO_NAO_PERMITIDA"));

        mvc.perform(post("/api/planos/" + id + "/cancelamento")).andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("CANCELADO"));
        mvc.perform(get("/api/planos/" + id + "/reservas")).andExpect(jsonPath("$.altitudes", hasSize(0)));
    }

    @Test
    void edicaoProgressivaEAbandono() throws Exception {
        long id = criarPlano("PR-PAS", "POA", "CWB", "2027-04-02T12:00");
        postJson("/api/planos/" + id + "/trechos", """
                {"aeroviaId": "R1", "altitude": 30000, "entrada": "2027-04-02T12:00", "passagem": "SOBREVOO"}
                """).andExpect(status().isOk()).andExpect(jsonPath("$.trechos", hasSize(1)));
        putJson("/api/planos/" + id + "/trechos/1", """
                {"aeroviaId": "R1", "altitude": 31000, "entrada": "2027-04-02T12:00", "passagem": "SOBREVOO"}
                """).andExpect(status().isOk()).andExpect(jsonPath("$.trechos[0].altitude").value(31000));
        mvc.perform(delete("/api/planos/" + id + "/trechos/1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.trechos", hasSize(0)));
        putJson("/api/planos/" + id, """
                {"pilotoId": 2, "aeronave": "PR-PAX", "origem": "POA", "destino": "FLN", "partida": "2027-04-02T13:00"}
                """).andExpect(status().isOk()).andExpect(jsonPath("$.destino").value("FLN"));

        mvc.perform(post("/api/planos/" + id + "/abandono")).andExpect(status().isOk())
                .andExpect(jsonPath("$.situacao").value("ABANDONADO"));
        mvc.perform(post("/api/planos/" + id + "/validacao")).andExpect(status().isConflict());
        mvc.perform(get("/api/planos/" + id)).andExpect(status().isOk());
    }

    @Test
    void aprovacaoReprovadaRetorna422ComAsViolacoes() throws Exception {
        long id = criarPlano("PT-PAR", "POA", "FLN", "2027-04-03T12:00");
        putJson("/api/planos/" + id + "/trechos", """
                {"trechos": [{"aeroviaId": "R1", "altitude": 30000, "entrada": "2027-04-03T12:00", "passagem": "POUSO",
                              "vaga": 1, "permanenciaMinutos": 30}]}
                """).andExpect(status().isOk());

        mvc.perform(post("/api/planos/" + id + "/aprovacao"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.codigo").value("PLANO_REPROVADO"))
                .andExpect(jsonPath("$.violacoes[0].codigo").value("RESTRICAO_AERONAVE"))
                .andExpect(jsonPath("$.violacoes[0].trecho").value(1));
        mvc.perform(get("/api/planos/" + id)).andExpect(jsonPath("$.situacao").value("EM_EDICAO"));
    }

    @Test
    void requisicoesMalformadasRetornam400() throws Exception {
        long id = criarPlano("PR-PAS", "POA", "CWB", "2027-04-04T12:00");
        postJson("/api/planos/" + id + "/trechos", """
                {"aeroviaId": "R1", "altitude": 25500, "entrada": "2027-04-04T12:00", "passagem": "SOBREVOO"}
                """).andExpect(status().isBadRequest()).andExpect(jsonPath("$.codigo").value("DADOS_INVALIDOS"));
        postJson("/api/planos/" + id + "/trechos", """
                {"aeroviaId": "R1", "altitude": 30000, "entrada": "2027-04-04T12:00", "passagem": "POUSO"}
                """).andExpect(status().isBadRequest());
        postJson("/api/planos/" + id + "/trechos", """
                {"aeroviaId": "R1", "entrada": "2027-04-04T12:00", "passagem": "SOBREVOO"}
                """).andExpect(status().isBadRequest()).andExpect(jsonPath("$.erros.altitude").exists());
        postJson("/api/planos", """
                {"pilotoId": 1, "aeronave": "PR-PAS", "origem": "POA", "destino": "CWB", "partida": "amanhã"}
                """).andExpect(status().isBadRequest()).andExpect(jsonPath("$.codigo").value("DADOS_INVALIDOS"));
        postJson("/api/aeronaves", """
                {"categoria": "BALAO", "prefixo": "PR-BAL", "velocidadeCruzeiroKmh": 20, "autonomiaKm": 50}
                """).andExpect(status().isBadRequest()).andExpect(jsonPath("$.codigo").value("DADOS_INVALIDOS"));
        postJson("/api/planos", "{ isto não é json").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("DADOS_INVALIDOS"));
        mvc.perform(get("/api/planos").param("situacao", "VOANDO")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("DADOS_INVALIDOS"));
        mvc.perform(get("/api/planos/abc")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("DADOS_INVALIDOS"));
        mvc.perform(get("/api/disponibilidade/aerovias/R1/altitudes").param("inicio", "2026-12-01T10:00"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.codigo").value("DADOS_INVALIDOS"));
        mvc.perform(delete("/api/planos/" + id + "/trechos/5")).andExpect(status().isBadRequest());
    }

    @Test
    void valoresMaioresQueOPermitidoSaoDadosInvalidosENaoConflito() throws Exception {
        postJson("/api/aerovias", """
                {"id": "AEROVIA-COM-IDENTIFICADOR-LONGO", "origem": "POA", "destino": "GRU", "distanciaKm": 10}
                """).andExpect(status().isBadRequest()).andExpect(jsonPath("$.codigo").value("DADOS_INVALIDOS"));
        postJson("/api/pilotos", "{\"nome\": \"" + "x".repeat(201) + "\"}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.codigo").value("DADOS_INVALIDOS"));
    }

    @Test
    void rotaOuMetodoInexistentesTambemTrazemCodigo() throws Exception {
        mvc.perform(get("/api/naoexiste")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("RECURSO_NAO_ENCONTRADO"));
        mvc.perform(delete("/api/aerovias/R1")).andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.codigo").value("METODO_NAO_SUPORTADO"));
    }

    @Test
    void recursosInexistentesRetornam404() throws Exception {
        mvc.perform(get("/api/planos/999999")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("RECURSO_NAO_ENCONTRADO"));
        mvc.perform(get("/api/aeroportos/ZZZ")).andExpect(status().isNotFound());
        postJson("/api/planos", """
                {"pilotoId": 1, "aeronave": "XX-XXX", "origem": "POA", "destino": "CWB", "partida": "2027-04-05T12:00"}
                """).andExpect(status().isNotFound());
    }

    @Test
    void consultaDeDisponibilidade() throws Exception {
        mvc.perform(get("/api/disponibilidade/aerovias/R1/altitudes")
                        .param("inicio", "2026-12-01T10:00").param("fim", "2026-12-01T12:00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slots", hasSize(2)))
                .andExpect(jsonPath("$.altitudesLivres", hasSize(11)));
        mvc.perform(get("/api/disponibilidade/aeroportos/FLN/vagas")
                        .param("inicio", "2026-12-01T10:00").param("fim", "2026-12-01T11:00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalVagas").value(16));
        mvc.perform(get("/api/disponibilidade/aeroportos/FLN/vagas")
                        .param("inicio", "2026-12-01T11:00").param("fim", "2026-12-01T10:00"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void documentacaoOpenApiDisponivel() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/planos/{id}/aprovacao']").exists());
    }
}
