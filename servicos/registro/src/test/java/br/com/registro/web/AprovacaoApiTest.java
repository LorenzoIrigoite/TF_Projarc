package br.com.registro.web;

import br.com.registro.service.RegistroAprovacaoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AprovacaoApiTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    RegistroAprovacaoService registro;

    @Test
    void listaEConsultaPorPlano() throws Exception {
        registro.registrar("""
                {
                  "eventId": "evt-api-1",
                  "planoId": 8,
                  "aprovadoEm": "2026-11-01T00:00:00",
                  "contractVersion": "1",
                  "pilotoNome": "Ana",
                  "origem": "POA",
                  "destino": "CWB",
                  "partidaPrevista": "2027-02-20T12:00:00"
                }
                """);

        mvc.perform(get("/api/aprovacoes")).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].eventId").value("evt-api-1"))
                .andExpect(jsonPath("$[0].planoId").value(8))
                .andExpect(jsonPath("$[0].payload.origem").value("POA"));

        mvc.perform(get("/api/aprovacoes/plano/8")).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].payload.eventId").value("evt-api-1"));

        mvc.perform(get("/api/aprovacoes/plano/99")).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }
}
