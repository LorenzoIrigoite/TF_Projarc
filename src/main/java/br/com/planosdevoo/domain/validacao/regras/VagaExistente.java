package br.com.planosdevoo.domain.validacao.regras;

import br.com.planosdevoo.domain.plano.Pouso;
import br.com.planosdevoo.domain.rede.Aeroporto;
import br.com.planosdevoo.domain.trajetoria.TrechoCalculado;
import br.com.planosdevoo.domain.validacao.ContextoValidacao;
import br.com.planosdevoo.domain.validacao.RegraValidacao;
import br.com.planosdevoo.domain.validacao.ResultadoValidacao;

public class VagaExistente implements RegraValidacao {

    @Override
    public void verificar(ContextoValidacao ctx, ResultadoValidacao r) {
        for (TrechoCalculado t : ctx.trajetoria().trechos()) {
            if (t.trecho().passagem() instanceof Pouso pouso) {
                Aeroporto aeroporto = ctx.aeroportos().get(t.aerovia().destino());
                if (aeroporto != null && !aeroporto.possuiVaga(pouso.numeroVaga())) {
                    r.adicionar("VAGA_INEXISTENTE", "O aeroporto " + aeroporto.codigo() + " possui vagas de 1 a "
                            + aeroporto.quantidadeVagas() + "; vaga " + pouso.numeroVaga() + " inexistente", t.ordem());
                }
            }
        }
    }
}
