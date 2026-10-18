package br.com.planosdevoo.adapters.in.web.dto;

import br.com.planosdevoo.domain.frota.Aeronave;
import br.com.planosdevoo.domain.frota.AeronaveComercialCarga;
import br.com.planosdevoo.domain.frota.AeronaveComercialPassageiros;
import br.com.planosdevoo.domain.frota.AeronaveParticular;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import io.swagger.v3.oas.annotations.media.DiscriminatorMapping;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Cadastro de aeronave; o campo {@code categoria} seleciona o tipo (uma nova categoria = novo subtipo). */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "categoria")
@JsonSubTypes({
        @JsonSubTypes.Type(value = AeronaveRequest.Particular.class, name = "PARTICULAR"),
        @JsonSubTypes.Type(value = AeronaveRequest.Passageiros.class, name = "COMERCIAL_PASSAGEIROS"),
        @JsonSubTypes.Type(value = AeronaveRequest.Carga.class, name = "COMERCIAL_CARGA")})
@Schema(oneOf = {AeronaveRequest.Particular.class, AeronaveRequest.Passageiros.class, AeronaveRequest.Carga.class},
        discriminatorProperty = "categoria",
        discriminatorMapping = {
                @DiscriminatorMapping(value = "PARTICULAR", schema = AeronaveRequest.Particular.class),
                @DiscriminatorMapping(value = "COMERCIAL_PASSAGEIROS", schema = AeronaveRequest.Passageiros.class),
                @DiscriminatorMapping(value = "COMERCIAL_CARGA", schema = AeronaveRequest.Carga.class)})
public sealed interface AeronaveRequest {

    Aeronave paraDominio();

    @Schema(name = "AeronaveParticular")
    record Particular(@Schema(example = "PT-ABC") @NotBlank String prefixo,
                      @Schema(example = "500") @NotNull @Positive Integer velocidadeCruzeiroKmh,
                      @Schema(example = "1500") @NotNull @Positive Integer autonomiaKm,
                      @NotBlank @Size(max = 200) String empresaManutencao) implements AeronaveRequest {
        @Override
        public Aeronave paraDominio() {
            return new AeronaveParticular(prefixo, velocidadeCruzeiroKmh, autonomiaKm, empresaManutencao);
        }
    }

    @Schema(name = "AeronaveComercialPassageiros")
    record Passageiros(@Schema(example = "PR-ABC") @NotBlank String prefixo,
                       @Schema(example = "850") @NotNull @Positive Integer velocidadeCruzeiroKmh,
                       @Schema(example = "3000") @NotNull @Positive Integer autonomiaKm,
                       @NotBlank @Size(max = 200) String companhiaAerea,
                       @Schema(example = "180") @NotNull @Positive Integer capacidadePassageiros) implements AeronaveRequest {
        @Override
        public Aeronave paraDominio() {
            return new AeronaveComercialPassageiros(prefixo, velocidadeCruzeiroKmh, autonomiaKm, companhiaAerea,
                    capacidadePassageiros);
        }
    }

    @Schema(name = "AeronaveComercialCarga")
    record Carga(@Schema(example = "PR-XYZ") @NotBlank String prefixo,
                 @Schema(example = "750") @NotNull @Positive Integer velocidadeCruzeiroKmh,
                 @Schema(example = "2500") @NotNull @Positive Integer autonomiaKm,
                 @NotBlank @Size(max = 200) String companhiaAerea,
                 @Schema(example = "20") @NotNull @Positive Integer capacidadeToneladas) implements AeronaveRequest {
        @Override
        public Aeronave paraDominio() {
            return new AeronaveComercialCarga(prefixo, velocidadeCruzeiroKmh, autonomiaKm, companhiaAerea,
                    capacidadeToneladas);
        }
    }
}
