package br.com.registro.web;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.LocalDateTime;

public record AprovacaoRegistroResponse(
        String eventId,
        long planoId,
        LocalDateTime recebidoEm,
        JsonNode payload
) {
}
