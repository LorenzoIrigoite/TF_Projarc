package br.com.registro.service;

import br.com.registro.persistence.AprovacaoRegistradaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class RegistroAprovacaoServiceTest {

    private static final String PAYLOAD = """
            {
              "eventId": "carga-inicial-aprovacao-1",
              "planoId": 1,
              "aprovadoEm": "2026-11-01T00:00:00",
              "contractVersion": "1",
              "criadorId": 1,
              "pilotoId": 1,
              "pilotoNome": "Ana",
              "aeronave": {
                "prefixo": "PR-PAS",
                "categoria": "COMERCIAL_PASSAGEIROS",
                "velocidadeCruzeiroKmh": 850,
                "autonomiaKm": 3000,
                "empresaManutencao": null,
                "companhiaAerea": "Exemplo",
                "capacidadePassageiros": 180,
                "capacidadeToneladas": null
              },
              "origem": "POA",
              "destino": "CWB",
              "partidaPrevista": "2027-02-20T12:00:00",
              "trechos": [],
              "pousos": [],
              "sobrevoos": [],
              "vagas": [],
              "permanencias": []
            }
            """;

    @Autowired
    RegistroAprovacaoService registro;

    @Autowired
    AprovacaoRegistradaRepository repositorio;

    @Test
    void mesmoEventIdDuasVezesGeraUmaLinha() {
        registro.registrar(PAYLOAD);
        registro.registrar(PAYLOAD);

        assertThat(repositorio.count()).isEqualTo(1);
        assertThat(repositorio.findByEventId("carga-inicial-aprovacao-1")).isPresent();
        assertThat(repositorio.findByPlanoIdOrderByRecebidoEmAsc(1)).hasSize(1);
    }

    @Test
    void eventIdsDistintosFicamDuasLinhas() {
        registro.registrar(PAYLOAD);
        registro.registrar(PAYLOAD.replace("carga-inicial-aprovacao-1", "carga-inicial-aprovacao-2")
                .replace("\"planoId\": 1", "\"planoId\": 2"));

        assertThat(repositorio.count()).isEqualTo(2);
    }

    @Test
    void jsonInvalidoNaoPersiste() {
        assertThatThrownBy(() -> registro.registrar("{")).isInstanceOf(MensagemInvalidaException.class);
        assertThatThrownBy(() -> registro.registrar("{\"planoId\":1}")).isInstanceOf(MensagemInvalidaException.class);
        assertThat(repositorio.count()).isZero();
    }
}
