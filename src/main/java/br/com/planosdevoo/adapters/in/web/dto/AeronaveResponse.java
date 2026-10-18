package br.com.planosdevoo.adapters.in.web.dto;

import br.com.planosdevoo.domain.frota.Aeronave;
import br.com.planosdevoo.domain.frota.AeronaveComercialCarga;
import br.com.planosdevoo.domain.frota.AeronaveComercialPassageiros;
import br.com.planosdevoo.domain.frota.AeronaveParticular;
import br.com.planosdevoo.domain.frota.CategoriaAeronave;
import com.fasterxml.jackson.annotation.JsonInclude;

/** Aeronave de qualquer categoria; atributos que não se aplicam à categoria são omitidos. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AeronaveResponse(String prefixo, CategoriaAeronave categoria, int velocidadeCruzeiroKmh, int autonomiaKm,
                               int alcanceSeguroKm, String empresaManutencao, String companhiaAerea,
                               Integer capacidadePassageiros, Integer capacidadeToneladas) {

    public static AeronaveResponse de(Aeronave a) {
        String empresa = a instanceof AeronaveParticular p ? p.empresaManutencao() : null;
        String companhia = switch (a) {
            case AeronaveComercialPassageiros p -> p.companhiaAerea();
            case AeronaveComercialCarga c -> c.companhiaAerea();
            default -> null;
        };
        Integer passageiros = a instanceof AeronaveComercialPassageiros p ? p.capacidadePassageiros() : null;
        Integer toneladas = a instanceof AeronaveComercialCarga c ? c.capacidadeToneladas() : null;
        return new AeronaveResponse(a.prefixo(), a.categoria(), a.velocidadeCruzeiroKmh(), a.autonomiaKm(),
                a.alcanceSeguroKm(), empresa, companhia, passageiros, toneladas);
    }
}
