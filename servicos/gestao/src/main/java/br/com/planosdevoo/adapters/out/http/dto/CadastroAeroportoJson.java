package br.com.planosdevoo.adapters.out.http.dto;

import br.com.planosdevoo.domain.rede.Aeroporto;

/** JSON do contrato {@code /api/aeroportos} do cadastro-rede. */
public record CadastroAeroportoJson(String codigo, String nome, Integer quantidadeVagas) {

    public Aeroporto paraDominio() {
        return new Aeroporto(codigo, nome, quantidadeVagas);
    }

    public static CadastroAeroportoJson de(Aeroporto aeroporto) {
        return new CadastroAeroportoJson(aeroporto.codigo(), aeroporto.nome(), aeroporto.quantidadeVagas());
    }
}
