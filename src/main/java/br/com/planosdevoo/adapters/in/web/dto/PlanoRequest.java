package br.com.planosdevoo.adapters.in.web.dto;

import br.com.planosdevoo.application.service.NovoPlano;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record PlanoRequest(
        @Schema(example = "1") @NotNull Long pilotoId,
        @Schema(example = "PR-PAS", description = "Prefixo da aeronave") @NotBlank @Size(max = 10) String aeronave,
        @Schema(example = "POA") @NotBlank @Size(max = 4) String origem,
        @Schema(example = "CWB") @NotBlank @Size(max = 4) String destino,
        @Schema(example = "2026-12-01T12:00:00", description = "Data e hora previstas para a partida")
        @NotNull LocalDateTime partida) {

    public NovoPlano paraComando() {
        return new NovoPlano(pilotoId, aeronave, origem, destino, partida);
    }
}
