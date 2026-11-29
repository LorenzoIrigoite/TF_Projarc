package br.com.planosdevoo.domain.plano;

import br.com.planosdevoo.domain.DadosInvalidosException;
import br.com.planosdevoo.domain.OperacaoNaoPermitidaException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Raiz de agregado do plano de voo. Garante que somente planos em edição sejam modificados e
 * controla as transições de situação. A validação do percurso fica em {@code ValidadorPlano}.
 */
public class PlanoDeVoo {

    private final Long id;
    private long pilotoId;
    private String prefixoAeronave;
    private String origem;
    private String destino;
    private LocalDateTime partidaPrevista;
    private SituacaoPlano situacao;
    private final List<Trecho> trechos;

    private PlanoDeVoo(Long id, long pilotoId, String prefixoAeronave, String origem, String destino,
                       LocalDateTime partidaPrevista, SituacaoPlano situacao, List<Trecho> trechos) {
        this.id = id;
        atribuirDados(pilotoId, prefixoAeronave, origem, destino, partidaPrevista);
        this.situacao = Objects.requireNonNull(situacao, "situacao");
        this.trechos = new ArrayList<>(trechos);
    }

    public static PlanoDeVoo novo(long pilotoId, String prefixoAeronave, String origem, String destino,
                                  LocalDateTime partidaPrevista) {
        return new PlanoDeVoo(null, pilotoId, prefixoAeronave, origem, destino, partidaPrevista,
                SituacaoPlano.EM_EDICAO, List.of());
    }

    /** Recria um plano já persistido, sem aplicar regras de transição. */
    public static PlanoDeVoo reconstituir(Long id, long pilotoId, String prefixoAeronave, String origem, String destino,
                                          LocalDateTime partidaPrevista, SituacaoPlano situacao, List<Trecho> trechos) {
        return new PlanoDeVoo(id, pilotoId, prefixoAeronave, origem, destino, partidaPrevista, situacao, trechos);
    }

    public void alterarDados(long pilotoId, String prefixoAeronave, String origem, String destino,
                             LocalDateTime partidaPrevista) {
        exigirEmEdicao();
        atribuirDados(pilotoId, prefixoAeronave, origem, destino, partidaPrevista);
    }

    public void definirPercurso(List<Trecho> novosTrechos) {
        exigirEmEdicao();
        trechos.clear();
        trechos.addAll(novosTrechos);
    }

    public void adicionarTrecho(Trecho trecho) {
        exigirEmEdicao();
        trechos.add(Objects.requireNonNull(trecho));
    }

    public void substituirTrecho(int ordem, Trecho trecho) {
        exigirEmEdicao();
        trechos.set(indice(ordem), Objects.requireNonNull(trecho));
    }

    public void removerTrecho(int ordem) {
        exigirEmEdicao();
        trechos.remove(indice(ordem));
    }

    public void exigirEmEdicao() {
        if (situacao != SituacaoPlano.EM_EDICAO) {
            throw new OperacaoNaoPermitidaException("Plano " + id + " está " + situacao + "; somente planos EM_EDICAO podem ser modificados, validados ou aprovados");
        }
    }

    public void aprovar() {
        transitarPara(SituacaoPlano.APROVADO);
    }

    public void abandonar() {
        transitarPara(SituacaoPlano.ABANDONADO);
    }

    /** Somente um plano aprovado cuja partida prevista ainda não ocorreu pode ser cancelado. */
    public void cancelar(LocalDateTime agora) {
        if (situacao == SituacaoPlano.APROVADO && !partidaPrevista.isAfter(agora)) {
            throw new OperacaoNaoPermitidaException("Plano " + id + " tinha partida prevista para " + partidaPrevista
                    + " e já foi executado; não pode ser cancelado");
        }
        transitarPara(SituacaoPlano.CANCELADO);
    }

    private void transitarPara(SituacaoPlano destinoSituacao) {
        if (!situacao.podeIrPara(destinoSituacao)) {
            throw new OperacaoNaoPermitidaException("Plano " + id + " não pode passar de " + situacao + " para " + destinoSituacao);
        }
        situacao = destinoSituacao;
    }

    private void atribuirDados(long pilotoId, String prefixoAeronave, String origem, String destino,
                               LocalDateTime partidaPrevista) {
        this.pilotoId = pilotoId;
        this.prefixoAeronave = Objects.requireNonNull(prefixoAeronave, "prefixoAeronave");
        this.origem = Objects.requireNonNull(origem, "origem");
        this.destino = Objects.requireNonNull(destino, "destino");
        this.partidaPrevista = Objects.requireNonNull(partidaPrevista, "partidaPrevista");
    }

    private int indice(int ordem) {
        if (ordem < 1 || ordem > trechos.size()) {
            throw new DadosInvalidosException("Trecho " + ordem + " inexistente; o percurso possui " + trechos.size() + " trecho(s)");
        }
        return ordem - 1;
    }

    public Long id() {
        return id;
    }

    public long pilotoId() {
        return pilotoId;
    }

    public String prefixoAeronave() {
        return prefixoAeronave;
    }

    public String origem() {
        return origem;
    }

    public String destino() {
        return destino;
    }

    public LocalDateTime partidaPrevista() {
        return partidaPrevista;
    }

    public SituacaoPlano situacao() {
        return situacao;
    }

    public List<Trecho> trechos() {
        return List.copyOf(trechos);
    }
}
