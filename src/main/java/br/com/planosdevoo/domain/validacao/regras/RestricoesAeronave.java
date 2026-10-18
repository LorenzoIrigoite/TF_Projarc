package br.com.planosdevoo.domain.validacao.regras;

import br.com.planosdevoo.domain.trajetoria.TrechoCalculado;
import br.com.planosdevoo.domain.validacao.ContextoValidacao;
import br.com.planosdevoo.domain.validacao.RegraValidacao;
import br.com.planosdevoo.domain.validacao.ResultadoValidacao;

/** Aplica as restrições de operação da categoria da aeronave a cada trecho (altitude e intervalo de uso). */
public class RestricoesAeronave implements RegraValidacao {

    @Override
    public void verificar(ContextoValidacao ctx, ResultadoValidacao r) {
        for (TrechoCalculado t : ctx.trajetoria().trechos()) {
            for (String mensagem : ctx.aeronave().verificarOperacao(t.trecho().altitude(), t.usoAerovia())) {
                r.adicionar("RESTRICAO_AERONAVE", "Aeronave " + ctx.aeronave().prefixo() + " ("
                        + ctx.aeronave().categoria() + "): " + mensagem, t.ordem());
            }
        }
    }
}
