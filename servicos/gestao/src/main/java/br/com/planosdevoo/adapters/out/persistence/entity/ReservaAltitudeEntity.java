package br.com.planosdevoo.adapters.out.persistence.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "reserva_altitude")
public class ReservaAltitudeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "reserva_altitude_seq")
    @SequenceGenerator(name = "reserva_altitude_seq", sequenceName = "reserva_altitude_seq", allocationSize = 50)
    private Long id;
    private long planoId;
    private String aeroviaId;
    private int altitude;
    private LocalDateTime slotInicio;

    protected ReservaAltitudeEntity() {
    }

    public ReservaAltitudeEntity(long planoId, String aeroviaId, int altitude, LocalDateTime slotInicio) {
        this.planoId = planoId;
        this.aeroviaId = aeroviaId;
        this.altitude = altitude;
        this.slotInicio = slotInicio;
    }

    public long getPlanoId() {
        return planoId;
    }

    public String getAeroviaId() {
        return aeroviaId;
    }

    public int getAltitude() {
        return altitude;
    }

    public LocalDateTime getSlotInicio() {
        return slotInicio;
    }
}
