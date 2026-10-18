package br.com.planosdevoo.adapters.out.persistence.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "plano_voo")
public class PlanoVooEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long pilotoId;
    private String prefixoAeronave;
    private String origem;
    private String destino;
    private LocalDateTime partidaPrevista;
    private String situacao;

    /** A coluna {@code ordem} guarda 0..n-1; no domínio a ordem dos trechos é 1..n. */
    @ElementCollection(fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    @CollectionTable(name = "trecho", joinColumns = @JoinColumn(name = "plano_id"))
    @OrderColumn(name = "ordem")
    private List<TrechoEmbeddable> trechos = new ArrayList<>();

    public PlanoVooEntity() {
    }

    public void atualizar(Long pilotoId, String prefixoAeronave, String origem, String destino,
                          LocalDateTime partidaPrevista, String situacao, List<TrechoEmbeddable> novosTrechos) {
        this.pilotoId = pilotoId;
        this.prefixoAeronave = prefixoAeronave;
        this.origem = origem;
        this.destino = destino;
        this.partidaPrevista = partidaPrevista;
        this.situacao = situacao;
        this.trechos.clear();
        this.trechos.addAll(novosTrechos);
    }

    public Long getId() {
        return id;
    }

    public Long getPilotoId() {
        return pilotoId;
    }

    public String getPrefixoAeronave() {
        return prefixoAeronave;
    }

    public String getOrigem() {
        return origem;
    }

    public String getDestino() {
        return destino;
    }

    public LocalDateTime getPartidaPrevista() {
        return partidaPrevista;
    }

    public String getSituacao() {
        return situacao;
    }

    public List<TrechoEmbeddable> getTrechos() {
        return trechos;
    }
}
