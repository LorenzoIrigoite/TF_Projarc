package br.com.registro.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "aprovacao_registrada")
public class AprovacaoRegistradaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, unique = true, length = 80)
    private String eventId;

    @Column(name = "plano_id", nullable = false)
    private long planoId;

    @Column(name = "payload_json", nullable = false, columnDefinition = "text")
    private String payloadJson;

    @Column(name = "recebido_em", nullable = false)
    private LocalDateTime recebidoEm;

    protected AprovacaoRegistradaEntity() {
    }

    public AprovacaoRegistradaEntity(String eventId, long planoId, String payloadJson, LocalDateTime recebidoEm) {
        this.eventId = eventId;
        this.planoId = planoId;
        this.payloadJson = payloadJson;
        this.recebidoEm = recebidoEm;
    }

    public Long getId() {
        return id;
    }

    public String getEventId() {
        return eventId;
    }

    public long getPlanoId() {
        return planoId;
    }

    public String getPayloadJson() {
        return payloadJson;
    }

    public LocalDateTime getRecebidoEm() {
        return recebidoEm;
    }
}
