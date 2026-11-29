package br.com.registro.service;

import br.com.registro.persistence.AprovacaoRegistradaEntity;
import br.com.registro.persistence.AprovacaoRegistradaRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class RegistroAprovacaoService {

    private static final Logger LOG = LoggerFactory.getLogger(RegistroAprovacaoService.class);

    private final AprovacaoRegistradaRepository repositorio;
    private final ObjectMapper json;
    private final Clock relogio;

    public RegistroAprovacaoService(AprovacaoRegistradaRepository repositorio, ObjectMapper json, Clock relogio) {
        this.repositorio = repositorio;
        this.json = json;
        this.relogio = relogio;
    }

    /**
     * Persiste a cópia integral da aprovação. Idempotente em {@code eventId}:
     * reentrega do mesmo evento não cria segunda linha. Exceção de persistência
     * propaga para o listener (sem ACK).
     */
    @Transactional
    public void registrar(String payloadJson) {
        JsonNode raiz = ler(payloadJson);
        String eventId = textoObrigatorio(raiz, "eventId");
        long planoId = planoId(raiz);

        if (repositorio.existsByEventId(eventId)) {
            LOG.info("Aprovação já registrada eventId={} planoId={}", eventId, planoId);
            return;
        }

        AprovacaoRegistradaEntity linha = new AprovacaoRegistradaEntity(
                eventId, planoId, payloadJson, LocalDateTime.now(relogio));
        try {
            repositorio.saveAndFlush(linha);
        } catch (DataIntegrityViolationException e) {
            if (repositorio.existsByEventId(eventId)) {
                LOG.info("Aprovação concorrente já registrada eventId={}", eventId);
                return;
            }
            throw e;
        }
        LOG.info("Aprovação registrada eventId={} planoId={}", eventId, planoId);
    }

    @Transactional(readOnly = true)
    public List<AprovacaoRegistradaEntity> listar() {
        return repositorio.findAllByOrderByRecebidoEmAsc();
    }

    @Transactional(readOnly = true)
    public List<AprovacaoRegistradaEntity> porPlano(long planoId) {
        return repositorio.findByPlanoIdOrderByRecebidoEmAsc(planoId);
    }

    private JsonNode ler(String payloadJson) {
        if (payloadJson == null || payloadJson.isBlank()) {
            throw new MensagemInvalidaException("Payload vazio");
        }
        try {
            return json.readTree(payloadJson);
        } catch (JsonProcessingException e) {
            throw new MensagemInvalidaException("JSON inválido", e);
        }
    }

    private static String textoObrigatorio(JsonNode raiz, String campo) {
        JsonNode no = raiz.get(campo);
        if (no == null || !no.isTextual() || no.asText().isBlank()) {
            throw new MensagemInvalidaException("Campo obrigatório ausente: " + campo);
        }
        return no.asText();
    }

    private static long planoId(JsonNode raiz) {
        JsonNode no = raiz.get("planoId");
        if (no == null || !no.canConvertToLong()) {
            throw new MensagemInvalidaException("Campo obrigatório ausente: planoId");
        }
        return no.asLong();
    }
}
