package br.com.planosdevoo.domain.validacao;

/**
 * Regra descumprida.
 *
 * @param trecho ordem do trecho envolvido (1..n), ou nulo quando a violação é do plano como um todo
 */
public record Violacao(String codigo, String mensagem, Integer trecho) {
}
