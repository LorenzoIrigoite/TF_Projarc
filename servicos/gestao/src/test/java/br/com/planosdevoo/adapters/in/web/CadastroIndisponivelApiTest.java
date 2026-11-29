package br.com.planosdevoo.adapters.in.web;

import br.com.planosdevoo.application.CadastroIndisponivelException;
import br.com.planosdevoo.application.service.DisponibilidadeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class CadastroIndisponivelApiTest {

    @Mock DisponibilidadeService disponibilidade;
    MockMvc mvc;

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.standaloneSetup(new DisponibilidadeController(disponibilidade))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void cadastroIndisponivelVira503ComCodigoDistinto() throws Exception {
        when(disponibilidade.vagas(eq("POA"), any(LocalDateTime.class), any(LocalDateTime.class))).thenThrow(
                new CadastroIndisponivelException("Cadastro da malha aérea indisponível; a operação não pode ser concluída"));

        mvc.perform(get("/api/disponibilidade/aeroportos/POA/vagas")
                        .param("inicio", "2026-12-01T10:00")
                        .param("fim", "2026-12-01T12:00")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.codigo").value("CADASTRO_INDISPONIVEL"))
                .andExpect(jsonPath("$.status").value(503));
    }
}
