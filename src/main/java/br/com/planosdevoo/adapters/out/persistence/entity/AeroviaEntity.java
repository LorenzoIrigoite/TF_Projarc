package br.com.planosdevoo.adapters.out.persistence.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

/** Aerovia imutável: o Hibernate nunca emite UPDATE para esta entidade. */
@Entity
@Immutable
@Table(name = "aerovia")
public class AeroviaEntity {

    @Id
    private String id;
    private String origem;
    private String destino;
    private int distanciaKm;

    protected AeroviaEntity() {
    }

    public AeroviaEntity(String id, String origem, String destino, int distanciaKm) {
        this.id = id;
        this.origem = origem;
        this.destino = destino;
        this.distanciaKm = distanciaKm;
    }

    public String getId() {
        return id;
    }

    public String getOrigem() {
        return origem;
    }

    public String getDestino() {
        return destino;
    }

    public int getDistanciaKm() {
        return distanciaKm;
    }
}
