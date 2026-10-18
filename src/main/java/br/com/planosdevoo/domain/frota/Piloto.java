package br.com.planosdevoo.domain.frota;

import br.com.planosdevoo.domain.DadosInvalidosException;

/** Piloto; {@code id} é nulo até ser persistido. */
public record Piloto(Long id, String nome) {

    public Piloto {
        if (nome == null || nome.isBlank()) {
            throw new DadosInvalidosException("Nome do piloto é obrigatório");
        }
    }
}
