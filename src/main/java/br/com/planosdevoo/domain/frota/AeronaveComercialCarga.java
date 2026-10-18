package br.com.planosdevoo.domain.frota;

import java.time.LocalTime;
import java.util.List;

public class AeronaveComercialCarga extends Aeronave {

    private static final List<RestricaoOperacao> RESTRICOES = List.of(
            new JanelaHoraria(LocalTime.MIDNIGHT, LocalTime.of(6, 0)));

    private final String companhiaAerea;
    private final int capacidadeToneladas;

    public AeronaveComercialCarga(String prefixo, int velocidadeCruzeiroKmh, int autonomiaKm,
                                  String companhiaAerea, int capacidadeToneladas) {
        super(prefixo, velocidadeCruzeiroKmh, autonomiaKm);
        exigirTexto(companhiaAerea, "Companhia aérea");
        exigirPositivo(capacidadeToneladas, "Capacidade de carga");
        this.companhiaAerea = companhiaAerea;
        this.capacidadeToneladas = capacidadeToneladas;
    }

    @Override
    public CategoriaAeronave categoria() {
        return CategoriaAeronave.COMERCIAL_CARGA;
    }

    @Override
    public List<RestricaoOperacao> restricoes() {
        return RESTRICOES;
    }

    public String companhiaAerea() {
        return companhiaAerea;
    }

    public int capacidadeToneladas() {
        return capacidadeToneladas;
    }
}
