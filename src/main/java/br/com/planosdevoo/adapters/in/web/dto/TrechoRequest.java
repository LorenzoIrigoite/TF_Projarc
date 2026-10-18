package br.com.planosdevoo.adapters.in.web.dto;

import br.com.planosdevoo.application.service.DadosTrecho;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record TrechoRequest(
        @Schema(example = "R1") @NotBlank @Size(max = 20) String aeroviaId,
        @Schema(example = "30000", description = "Pés: 25000 a 35000 em incrementos de 1000") @NotNull Integer altitude,
        @Schema(example = "2026-12-01T12:00:00", description = "Horário previsto de entrada na aerovia")
        @NotNull LocalDateTime entrada,
        @Schema(description = "O que ocorre ao chegar ao destino da aerovia") @NotNull TipoPassagem passagem,
        @Schema(example = "2", description = "Vaga pretendida (obrigatória no pouso)") Integer vaga,
        @Schema(example = "60", description = "Permanência em minutos (obrigatória no pouso)") Integer permanenciaMinutos) {

    public enum TipoPassagem { SOBREVOO, POUSO }

    public DadosTrecho paraComando() {
        return new DadosTrecho(aeroviaId, altitude, entrada, passagem == TipoPassagem.POUSO, vaga, permanenciaMinutos);
    }
}
