package br.com.cadastro.web;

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CadastroApiTest {

    @Autowired
    MockMvc mvc;

    private ResultActions postJson(String url, String corpo) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(corpo));
    }

    @Test
    void seedInicialEFiltrosDeAerovia() throws Exception {
        mvc.perform(get("/api/aeroportos")).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].codigo", hasItems("POA", "FLN", "CWB", "GRU")));

        mvc.perform(get("/api/aerovias").param("origem", "POA")).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].id", hasItems("R1", "R2")));

        mvc.perform(get("/api/aerovias").param("destino", "POA")).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].id", hasItems("R3", "R8")));

        mvc.perform(get("/api/aerovias").param("origem", "FLN").param("destino", "CWB"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value("R4"));

        mvc.perform(get("/api/aerovias/R4")).andExpect(status().isOk())
                .andExpect(jsonPath("$.distanciaKm").value(245));
    }

    @Test
    void postDuplicadoNaoSubstituiERetorna409() throws Exception {
        postJson("/api/aeroportos", """
                {"codigo": "POA", "nome": "Tentativa de substituição", "quantidadeVagas": 1}
                """).andExpect(status().isConflict())
                .andExpect(header().string("Content-Type", containsString("application/problem+json")))
                .andExpect(jsonPath("$.codigo").value("RECURSO_DUPLICADO"));

        mvc.perform(get("/api/aeroportos/POA")).andExpect(status().isOk())
                .andExpect(jsonPath("$.quantidadeVagas").value(41))
                .andExpect(jsonPath("$.nome", containsString("Porto Alegre")));

        postJson("/api/aerovias", """
                {"id": "R1", "origem": "POA", "destino": "GRU", "distanciaKm": 1}
                """).andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("RECURSO_DUPLICADO"));

        mvc.perform(get("/api/aerovias/R1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.destino").value("FLN"))
                .andExpect(jsonPath("$.distanciaKm").value(363));
    }

    @Test
    void vagasSeguemRotuloPt1E404EmRecursoAusente() throws Exception {
        mvc.perform(get("/api/aeroportos/POA/vagas")).andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value("POA"))
                .andExpect(jsonPath("$.quantidadeVagas").value(41))
                .andExpect(jsonPath("$.vagas[0]").value("POA-01"))
                .andExpect(jsonPath("$.vagas[40]").value("POA-41"));

        mvc.perform(get("/api/aeroportos/ZZZ")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("RECURSO_NAO_ENCONTRADO"));
        mvc.perform(get("/api/aerovias/R404")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("RECURSO_NAO_ENCONTRADO"));
    }

    @Test
    void aeroviaExigeAeroportosExistentesENaoAceitaPut() throws Exception {
        postJson("/api/aerovias", """
                {"id": "R99", "origem": "POA", "destino": "ZZZ", "distanciaKm": 100}
                """).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("RECURSO_NAO_ENCONTRADO"));

        postJson("/api/aeroportos", """
                {"codigo": "SDU", "nome": "Santos Dumont", "quantidadeVagas": 20}
                """).andExpect(status().isCreated());
        postJson("/api/aerovias", """
                {"id": "R20", "origem": "GRU", "destino": "SDU", "distanciaKm": 340}
                """).andExpect(status().isCreated()).andExpect(jsonPath("$.destino").value("SDU"));

        mvc.perform(put("/api/aerovias/R20").contentType(MediaType.APPLICATION_JSON).content("""
                {"id": "R20", "origem": "GRU", "destino": "SDU", "distanciaKm": 1}
                """)).andExpect(status().isMethodNotAllowed());
    }
}
