package br.com.planosdevoo.domain.validacao.regras;

import br.com.planosdevoo.domain.trajetoria.TrechoCalculado;
import br.com.planosdevoo.domain.validacao.ContextoValidacao;
import br.com.planosdevoo.domain.validacao.RegraValidacao;
import br.com.planosdevoo.domain.validacao.ResultadoValidacao;

/**
 * A entrada prevista de cada trecho deve ser a esperada: a partida (1º trecho), a chegada calculada
 * após sobrevoo, ou a chegada calculada + permanência após pouso intermediário.
 */
public class HorariosConsistentes implements RegraValidacao {

    @Override
    public void verificar(ContextoValidacao ctx, ResultadoValidacao r) {
        for (TrechoCalculado t : ctx.trajetoria().trechos()) {
            if (!t.trecho().entradaPrevista().equals(t.entradaEsperada())) {
                String referencia = t.ordem() == 1 ? "a partida prevista do plano"
                        : ctx.trajetoria().trechos().get(t.ordem() - 2).pouso()
                        ? "a chegada calculada do trecho anterior + permanência"
                        : "a chegada calculada do trecho anterior (sobrevoo)";
                r.adicionar("HORARIO_INCOMPATIVEL", "Entrada prevista " + RegraValidacao.formatar(t.trecho().entradaPrevista())
                        + " no trecho " + t.ordem() + " difere da esperada " + RegraValidacao.formatar(t.entradaEsperada())
                        + ", que corresponde a " + referencia, t.ordem());
            }
        }
    }
}
