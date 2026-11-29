package br.com.cadastro.web.dto;

import br.com.cadastro.model.Aerovia;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record AeroviaDto(
        @Schema(example = "R9") @NotBlank @Size(max = 20) String id,
        @Schema(example = "GRU") @NotBlank @Size(max = 4) String origem,
        @Schema(example = "BSB") @NotBlank @Size(max = 4) String destino,
        @Schema(example = "870", description = "Distância em quilômetros") @NotNull @Positive Integer distanciaKm) {

    public static AeroviaDto de(Aerovia a) {
        return new AeroviaDto(a.id(), a.origem(), a.destino(), a.distanciaKm());
    }

    public Aerovia paraDominio() {
        return new Aerovia(id, origem, destino, distanciaKm);
    }
}
