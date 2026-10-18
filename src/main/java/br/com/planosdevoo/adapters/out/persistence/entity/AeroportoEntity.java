package br.com.planosdevoo.adapters.out.persistence.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "aeroporto")
public class AeroportoEntity {

    @Id
    private String codigo;
    private String nome;
    private int quantidadeVagas;

    protected AeroportoEntity() {
    }

    public AeroportoEntity(String codigo, String nome, int quantidadeVagas) {
        this.codigo = codigo;
        this.nome = nome;
        this.quantidadeVagas = quantidadeVagas;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNome() {
        return nome;
    }

    public int getQuantidadeVagas() {
        return quantidadeVagas;
    }
}
