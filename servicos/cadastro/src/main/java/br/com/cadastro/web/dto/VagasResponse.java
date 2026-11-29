package br.com.cadastro.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record VagasResponse(
        @Schema(example = "POA") String codigo,
        @Schema(example = "41") int quantidadeVagas,
        @Schema(description = "Rótulos no padrão PT1 (POA-01, POA-02, …)") List<String> vagas) {
}
