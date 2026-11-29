package br.com.planosdevoo.domain.frota;

import br.com.planosdevoo.domain.Altitude;

import java.util.List;
import java.util.Set;

public class AeronaveParticular extends Aeronave {

    private static final List<RestricaoOperacao> RESTRICOES = List.of(
            new AltitudesPermitidas(Set.of(new Altitude(25000), new Altitude(26000), new Altitude(27000))));

    private final String empresaManutencao;

    public AeronaveParticular(String prefixo, int velocidadeCruzeiroKmh, int autonomiaKm, String empresaManutencao) {
        super(prefixo, velocidadeCruzeiroKmh, autonomiaKm);
        exigirTexto(empresaManutencao, "Empresa responsável pela manutenção");
        this.empresaManutencao = empresaManutencao;
    }

    @Override
    public CategoriaAeronave categoria() {
        return CategoriaAeronave.PARTICULAR;
    }

    @Override
    public List<RestricaoOperacao> restricoes() {
        return RESTRICOES;
    }

    public String empresaManutencao() {
        return empresaManutencao;
    }
}
