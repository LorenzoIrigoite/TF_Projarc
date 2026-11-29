package br.com.planosdevoo.adapters.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "outbox_aprovacao")
public class OutboxAprovacaoEntity {

    public enum Status {
        PENDENTE, PUBLICADO, ERRO
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String eventId;

    @Column(nullable = false, columnDefinition = "text")
    private String payloadJson;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status;

    @Column(nullable = false)
    private LocalDateTime criadoEm;

    private LocalDateTime publicadoEm;

    @Column(length = 1000)
    private String ultimoErro;

    protected OutboxAprovacaoEntity() {
    }

    public OutboxAprovacaoEntity(String eventId, String payloadJson, LocalDateTime criadoEm) {
        this.eventId = eventId;
        this.payloadJson = payloadJson;
        this.status = Status.PENDENTE;
        this.criadoEm = criadoEm;
    }

    public void marcarPublicado(LocalDateTime quando) {
        this.status = Status.PUBLICADO;
        this.publicadoEm = quando;
        this.ultimoErro = null;
    }

    /** Mantém PENDENTE para retentativa; grava o motivo observável. */
    public void registrarFalhaTemporaria(String erro) {
        this.status = Status.PENDENTE;
        this.ultimoErro = erro == null ? null : erro.substring(0, Math.min(erro.length(), 1000));
    }

    /** Reserva o status ERRO só para falhas definitivas (não usado no worker de publicação). */
    public void marcarErro(String erro) {
        this.status = Status.ERRO;
        this.ultimoErro = erro == null ? null : erro.substring(0, Math.min(erro.length(), 1000));
    }

    public Long getId() {
        return id;
    }

    public String getEventId() {
        return eventId;
    }

    public String getPayloadJson() {
        return payloadJson;
    }

    public Status getStatus() {
        return status;
    }

    public LocalDateTime getCriadoEm() {
        return criadoEm;
    }

    public LocalDateTime getPublicadoEm() {
        return publicadoEm;
    }

    public String getUltimoErro() {
        return ultimoErro;
    }
}
