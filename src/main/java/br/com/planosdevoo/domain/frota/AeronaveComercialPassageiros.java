package br.com.planosdevoo.domain.frota;

import br.com.planosdevoo.domain.Altitude;

import java.util.List;

public class AeronaveComercialPassageiros extends Aeronave {

    private static final List<RestricaoOperacao> RESTRICOES = List.of(new AltitudeMinima(new Altitude(28000)));

    private final String companhiaAerea;
    private final int capacidadePassageiros;

    public AeronaveComercialPassageiros(String prefixo, int velocidadeCruzeiroKmh, int autonomiaKm,
                                        String companhiaAerea, int capacidadePassageiros) {
        super(prefixo, velocidadeCruzeiroKmh, autonomiaKm);
        exigirTexto(companhiaAerea, "Companhia aérea");
        exigirPositivo(capacidadePassageiros, "Capacidade de passageiros");
        this.companhiaAerea = companhiaAerea;
        this.capacidadePassageiros = capacidadePassageiros;
    }

    @Override
    public CategoriaAeronave categoria() {
        return CategoriaAeronave.COMERCIAL_PASSAGEIROS;
    }

    @Override
    public List<RestricaoOperacao> restricoes() {
        return RESTRICOES;
    }

    public String companhiaAerea() {
        return companhiaAerea;
    }

    public int capacidadePassageiros() {
        return capacidadePassageiros;
    }
}
