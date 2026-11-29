package br.com.registro.web;

import br.com.registro.persistence.AprovacaoRegistradaEntity;
import br.com.registro.service.RegistroAprovacaoService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/aprovacoes")
public class AprovacaoController {

    private final RegistroAprovacaoService registro;
    private final ObjectMapper json;

    public AprovacaoController(RegistroAprovacaoService registro, ObjectMapper json) {
        this.registro = registro;
        this.json = json;
    }

    @GetMapping
    public List<AprovacaoRegistroResponse> listar() {
        return registro.listar().stream().map(this::paraResposta).toList();
    }

    @GetMapping("/plano/{planoId}")
    public List<AprovacaoRegistroResponse> porPlano(@PathVariable long planoId) {
        return registro.porPlano(planoId).stream().map(this::paraResposta).toList();
    }

    private AprovacaoRegistroResponse paraResposta(AprovacaoRegistradaEntity e) {
        try {
            return new AprovacaoRegistroResponse(
                    e.getEventId(), e.getPlanoId(), e.getRecebidoEm(), json.readTree(e.getPayloadJson()));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("payload_json inválido eventId=" + e.getEventId(), ex);
        }
    }
}
