package br.com.planosdevoo.adapters.in.web.dto;

import br.com.planosdevoo.domain.rede.Aerovia;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AeroviaDto(
        @Schema(example = "R9") @NotBlank String id,
        @Schema(example = "GRU") @NotBlank String origem,
        @Schema(example = "BSB") @NotBlank String destino,
        @Schema(example = "870", description = "Distância em quilômetros") @NotNull @Positive Integer distanciaKm) {

    public static AeroviaDto de(Aerovia a) {
        return new AeroviaDto(a.id(), a.origem(), a.destino(), a.distanciaKm());
    }

    public Aerovia paraDominio() {
        return new Aerovia(id, origem, destino, distanciaKm);
    }
}
