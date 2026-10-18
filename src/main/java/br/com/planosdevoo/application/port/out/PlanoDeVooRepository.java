package br.com.planosdevoo.application.port.out;

import br.com.planosdevoo.domain.plano.PlanoDeVoo;
import br.com.planosdevoo.domain.plano.SituacaoPlano;

import java.util.List;
import java.util.Optional;

public interface PlanoDeVooRepository {

    PlanoDeVoo salvar(PlanoDeVoo plano);

    Optional<PlanoDeVoo> buscar(long id);

    /** Carrega o plano com bloqueio pessimista (SELECT ... FOR UPDATE); exige transação ativa. */
    Optional<PlanoDeVoo> buscarParaAtualizacao(long id);

    List<PlanoDeVoo> listar(Optional<SituacaoPlano> situacao);

    boolean existeAlgum();
}
