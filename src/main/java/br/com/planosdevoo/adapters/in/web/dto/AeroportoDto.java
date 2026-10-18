package br.com.planosdevoo.adapters.in.web.dto;

import br.com.planosdevoo.domain.rede.Aeroporto;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AeroportoDto(
        @Schema(example = "BSB") @NotBlank String codigo,
        @Schema(example = "Aeroporto Internacional de Brasília") @NotBlank String nome,
        @Schema(example = "30") @NotNull @Positive Integer quantidadeVagas) {

    public static AeroportoDto de(Aeroporto a) {
        return new AeroportoDto(a.codigo(), a.nome(), a.quantidadeVagas());
    }

    public Aeroporto paraDominio() {
        return new Aeroporto(codigo, nome, quantidadeVagas);
    }
}
