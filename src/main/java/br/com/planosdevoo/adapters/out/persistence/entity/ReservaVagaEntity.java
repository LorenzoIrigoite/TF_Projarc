package br.com.planosdevoo.adapters.out.persistence.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "reserva_vaga")
public class ReservaVagaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "reserva_vaga_seq")
    @SequenceGenerator(name = "reserva_vaga_seq", sequenceName = "reserva_vaga_seq", allocationSize = 50)
    private Long id;
    private long planoId;
    private String codigoAeroporto;
    private int numeroVaga;
    private LocalDateTime slotInicio;

    protected ReservaVagaEntity() {
    }

    public ReservaVagaEntity(long planoId, String codigoAeroporto, int numeroVaga, LocalDateTime slotInicio) {
        this.planoId = planoId;
        this.codigoAeroporto = codigoAeroporto;
        this.numeroVaga = numeroVaga;
        this.slotInicio = slotInicio;
    }

    public long getPlanoId() {
        return planoId;
    }

    public String getCodigoAeroporto() {
        return codigoAeroporto;
    }

    public int getNumeroVaga() {
        return numeroVaga;
    }

    public LocalDateTime getSlotInicio() {
        return slotInicio;
    }
}
