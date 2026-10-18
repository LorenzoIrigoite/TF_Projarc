package br.com.planosdevoo.adapters.out.persistence;

import br.com.planosdevoo.adapters.out.persistence.entity.PlanoVooEntity;
import br.com.planosdevoo.adapters.out.persistence.entity.TrechoEmbeddable;
import br.com.planosdevoo.adapters.out.persistence.jpa.PlanoVooJpaRepository;
import br.com.planosdevoo.application.port.out.PlanoDeVooRepository;
import br.com.planosdevoo.domain.Altitude;
import br.com.planosdevoo.domain.plano.Passagem;
import br.com.planosdevoo.domain.plano.PlanoDeVoo;
import br.com.planosdevoo.domain.plano.Pouso;
import br.com.planosdevoo.domain.plano.SituacaoPlano;
import br.com.planosdevoo.domain.plano.Sobrevoo;
import br.com.planosdevoo.domain.plano.Trecho;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Component
class PlanoDeVooPersistenceAdapter implements PlanoDeVooRepository {

    private final PlanoVooJpaRepository jpa;

    PlanoDeVooPersistenceAdapter(PlanoVooJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional
    public PlanoDeVoo salvar(PlanoDeVoo plano) {
        PlanoVooEntity entidade = plano.id() == null
                ? new PlanoVooEntity()
                : jpa.findById(plano.id()).orElseThrow(() -> new IllegalStateException("Plano " + plano.id() + " não persistido"));
        entidade.atualizar(plano.pilotoId(), plano.prefixoAeronave(), plano.origem(), plano.destino(),
                plano.partidaPrevista(), plano.situacao().name(),
                plano.trechos().stream().map(PlanoDeVooPersistenceAdapter::paraEmbeddable).toList());
        return paraDominio(jpa.saveAndFlush(entidade));
    }

    @Override
    public Optional<PlanoDeVoo> buscar(long id) {
        return jpa.findById(id).map(PlanoDeVooPersistenceAdapter::paraDominio);
    }

    @Override
    public Optional<PlanoDeVoo> buscarParaAtualizacao(long id) {
        return jpa.buscarComLock(id).map(PlanoDeVooPersistenceAdapter::paraDominio);
    }

    @Override
    public List<PlanoDeVoo> listar(Optional<SituacaoPlano> situacao) {
        List<PlanoVooEntity> entidades = situacao
                .map(s -> jpa.findBySituacaoOrderById(s.name()))
                .orElseGet(jpa::findAllByOrderById);
        return entidades.stream().map(PlanoDeVooPersistenceAdapter::paraDominio).toList();
    }

    @Override
    public boolean existeAlgum() {
        return jpa.count() > 0;
    }

    private static TrechoEmbeddable paraEmbeddable(Trecho t) {
        return switch (t.passagem()) {
            case Sobrevoo s -> new TrechoEmbeddable(t.aeroviaId(), t.altitude().pes(), t.entradaPrevista(),
                    TrechoEmbeddable.SOBREVOO, null, null);
            case Pouso p -> new TrechoEmbeddable(t.aeroviaId(), t.altitude().pes(), t.entradaPrevista(),
                    TrechoEmbeddable.POUSO, p.numeroVaga(), p.permanenciaMinutos());
        };
    }

    private static Trecho paraDominio(TrechoEmbeddable e) {
        Passagem passagem = TrechoEmbeddable.POUSO.equals(e.getTipoPassagem())
                ? new Pouso(e.getNumeroVaga(), e.getPermanenciaMinutos())
                : new Sobrevoo();
        return new Trecho(e.getAeroviaId(), new Altitude(e.getAltitude()), e.getEntradaPrevista(), passagem);
    }

    private static PlanoDeVoo paraDominio(PlanoVooEntity e) {
        return PlanoDeVoo.reconstituir(e.getId(), e.getPilotoId(), e.getPrefixoAeronave(), e.getOrigem(), e.getDestino(),
                e.getPartidaPrevista(), SituacaoPlano.valueOf(e.getSituacao()),
                e.getTrechos().stream().map(PlanoDeVooPersistenceAdapter::paraDominio).toList());
    }
}
