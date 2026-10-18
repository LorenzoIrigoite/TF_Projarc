package br.com.planosdevoo.domain.plano;

/** O que ocorre ao chegar ao aeroporto de destino de um trecho. */
public sealed interface Passagem permits Sobrevoo, Pouso {
}
