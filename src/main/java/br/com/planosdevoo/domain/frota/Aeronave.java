package br.com.planosdevoo.domain.frota;

import br.com.planosdevoo.domain.Altitude;
import br.com.planosdevoo.domain.DadosInvalidosException;
import br.com.planosdevoo.domain.tempo.Intervalo;

import java.util.List;
import java.util.Optional;

/**
 * Aeronave identificada por prefixo único. Cada categoria (subclasse) declara suas próprias
 * restrições de operação; o restante do sistema depende apenas desta abstração.
 */
public abstract class Aeronave {

    /** Margem de segurança: a distância sem reabastecimento não pode passar de 85% da autonomia. */
    public static final int PERCENTUAL_AUTONOMIA_UTILIZAVEL = 85;

    private final String prefixo;
    private final int velocidadeCruzeiroKmh;
    private final int autonomiaKm;

    protected Aeronave(String prefixo, int velocidadeCruzeiroKmh, int autonomiaKm) {
        if (prefixo == null || !prefixo.matches("[A-Z]{2}-[A-Z]{3}")) {
            throw new DadosInvalidosException("Prefixo inválido: " + prefixo + " (formato AA-AAA)");
        }
        if (velocidadeCruzeiroKmh <= 0) {
            throw new DadosInvalidosException("Velocidade de cruzeiro deve ser positiva");
        }
        if (autonomiaKm <= 0) {
            throw new DadosInvalidosException("Autonomia deve ser positiva");
        }
        this.prefixo = prefixo;
        this.velocidadeCruzeiroKmh = velocidadeCruzeiroKmh;
        this.autonomiaKm = autonomiaKm;
    }

    public abstract CategoriaAeronave categoria();

    public abstract List<RestricaoOperacao> restricoes();

    /** @return mensagens de todas as restrições violadas (vazio = pode operar). */
    public List<String> verificarOperacao(Altitude altitude, Intervalo usoAerovia) {
        return restricoes().stream()
                .map(r -> r.verificar(altitude, usoAerovia))
                .flatMap(Optional::stream)
                .toList();
    }

    public boolean dentroDaAutonomia(int distanciaKm) {
        return distanciaKm * 100 <= autonomiaKm * PERCENTUAL_AUTONOMIA_UTILIZAVEL;
    }

    public int alcanceSeguroKm() {
        return autonomiaKm * PERCENTUAL_AUTONOMIA_UTILIZAVEL / 100;
    }

    protected static void exigirTexto(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new DadosInvalidosException(campo + " é obrigatório");
        }
    }

    protected static void exigirPositivo(int valor, String campo) {
        if (valor <= 0) {
            throw new DadosInvalidosException(campo + " deve ser positivo");
        }
    }

    public String prefixo() {
        return prefixo;
    }

    public int velocidadeCruzeiroKmh() {
        return velocidadeCruzeiroKmh;
    }

    public int autonomiaKm() {
        return autonomiaKm;
    }
}
