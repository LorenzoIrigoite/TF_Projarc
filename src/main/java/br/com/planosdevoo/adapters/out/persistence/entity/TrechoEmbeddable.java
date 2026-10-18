package br.com.planosdevoo.adapters.out.persistence.entity;

import jakarta.persistence.Embeddable;

import java.time.LocalDateTime;

@Embeddable
public class TrechoEmbeddable {

    public static final String SOBREVOO = "SOBREVOO";
    public static final String POUSO = "POUSO";

    private String aeroviaId;
    private int altitude;
    private LocalDateTime entradaPrevista;
    private String tipoPassagem;
    private Integer numeroVaga;
    private Integer permanenciaMinutos;

    protected TrechoEmbeddable() {
    }

    public TrechoEmbeddable(String aeroviaId, int altitude, LocalDateTime entradaPrevista, String tipoPassagem,
                            Integer numeroVaga, Integer permanenciaMinutos) {
        this.aeroviaId = aeroviaId;
        this.altitude = altitude;
        this.entradaPrevista = entradaPrevista;
        this.tipoPassagem = tipoPassagem;
        this.numeroVaga = numeroVaga;
        this.permanenciaMinutos = permanenciaMinutos;
    }

    public String getAeroviaId() {
        return aeroviaId;
    }

    public int getAltitude() {
        return altitude;
    }

    public LocalDateTime getEntradaPrevista() {
        return entradaPrevista;
    }

    public String getTipoPassagem() {
        return tipoPassagem;
    }

    public Integer getNumeroVaga() {
        return numeroVaga;
    }

    public Integer getPermanenciaMinutos() {
        return permanenciaMinutos;
    }
}
