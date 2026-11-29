package br.com.planosdevoo.adapters.out.http.dto;

import br.com.planosdevoo.domain.rede.Aerovia;

/** JSON do contrato {@code /api/aerovias} do cadastro-rede. */
public record CadastroAeroviaJson(String id, String origem, String destino, Integer distanciaKm) {

    public Aerovia paraDominio() {
        return new Aerovia(id, origem, destino, distanciaKm);
    }

    public static CadastroAeroviaJson de(Aerovia aerovia) {
        return new CadastroAeroviaJson(aerovia.id(), aerovia.origem(), aerovia.destino(), aerovia.distanciaKm());
    }
}
