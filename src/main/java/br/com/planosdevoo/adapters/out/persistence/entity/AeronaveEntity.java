package br.com.planosdevoo.adapters.out.persistence.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Tabela única para todas as categorias; as colunas específicas de cada categoria são anuláveis. */
@Entity
@Table(name = "aeronave")
public class AeronaveEntity {

    @Id
    private String prefixo;
    private String categoria;
    private int velocidadeCruzeiroKmh;
    private int autonomiaKm;
    private String empresaManutencao;
    private String companhiaAerea;
    private Integer capacidadePassageiros;
    private Integer capacidadeToneladas;

    protected AeronaveEntity() {
    }

    public AeronaveEntity(String prefixo, String categoria, int velocidadeCruzeiroKmh, int autonomiaKm,
                          String empresaManutencao, String companhiaAerea,
                          Integer capacidadePassageiros, Integer capacidadeToneladas) {
        this.prefixo = prefixo;
        this.categoria = categoria;
        this.velocidadeCruzeiroKmh = velocidadeCruzeiroKmh;
        this.autonomiaKm = autonomiaKm;
        this.empresaManutencao = empresaManutencao;
        this.companhiaAerea = companhiaAerea;
        this.capacidadePassageiros = capacidadePassageiros;
        this.capacidadeToneladas = capacidadeToneladas;
    }

    public String getPrefixo() {
        return prefixo;
    }

    public String getCategoria() {
        return categoria;
    }

    public int getVelocidadeCruzeiroKmh() {
        return velocidadeCruzeiroKmh;
    }

    public int getAutonomiaKm() {
        return autonomiaKm;
    }

    public String getEmpresaManutencao() {
        return empresaManutencao;
    }

    public String getCompanhiaAerea() {
        return companhiaAerea;
    }

    public Integer getCapacidadePassageiros() {
        return capacidadePassageiros;
    }

    public Integer getCapacidadeToneladas() {
        return capacidadeToneladas;
    }
}
