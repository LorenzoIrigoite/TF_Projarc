package br.com.planosdevoo.domain.validacao;

import java.util.ArrayList;
import java.util.List;

/** Acumula as violações encontradas por todas as regras. */
public final class ResultadoValidacao {

    private final List<Violacao> violacoes = new ArrayList<>();

    public void adicionar(String codigo, String mensagem, Integer trecho) {
        violacoes.add(new Violacao(codigo, mensagem, trecho));
    }

    public boolean valido() {
        return violacoes.isEmpty();
    }

    public List<Violacao> violacoes() {
        return List.copyOf(violacoes);
    }
}
