package br.com.planosdevoo.domain.rede;

import br.com.planosdevoo.domain.DadosInvalidosException;

/**
 * Aeroporto identificado por código único. As vagas de estacionamento são numeradas de 1 a
 * {@code quantidadeVagas}; qualquer vaga recebe qualquer aeronave.
 */
public record Aeroporto(String codigo, String nome, int quantidadeVagas) {

    public Aeroporto {
        if (codigo == null || !codigo.matches("[A-Z]{3,4}")) {
            throw new DadosInvalidosException("Código de aeroporto inválido: " + codigo + " (use 3 ou 4 letras maiúsculas)");
        }
        if (nome == null || nome.isBlank()) {
            throw new DadosInvalidosException("Nome do aeroporto é obrigatório");
        }
        if (quantidadeVagas < 1) {
            throw new DadosInvalidosException("Aeroporto deve possuir ao menos uma vaga");
        }
    }

    public boolean possuiVaga(int numero) {
        return numero >= 1 && numero <= quantidadeVagas;
    }

    public String rotuloVaga(int numero) {
        return rotuloVaga(codigo, numero);
    }

    public static String rotuloVaga(String codigoAeroporto, int numero) {
        return String.format("%s-%02d", codigoAeroporto, numero);
    }
}
