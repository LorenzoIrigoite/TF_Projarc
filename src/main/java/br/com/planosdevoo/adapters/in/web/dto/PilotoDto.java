package br.com.planosdevoo.adapters.in.web.dto;

import br.com.planosdevoo.domain.frota.Piloto;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record PilotoDto(
        @Schema(accessMode = Schema.AccessMode.READ_ONLY, example = "100") Long id,
        @Schema(example = "Gabriela Nunes") @NotBlank String nome) {

    public static PilotoDto de(Piloto p) {
        return new PilotoDto(p.id(), p.nome());
    }
}
