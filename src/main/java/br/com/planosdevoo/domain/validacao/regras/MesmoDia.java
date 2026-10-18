package br.com.planosdevoo.domain.validacao.regras;

import br.com.planosdevoo.domain.validacao.ContextoValidacao;
import br.com.planosdevoo.domain.validacao.RegraValidacao;
import br.com.planosdevoo.domain.validacao.ResultadoValidacao;

/** A chegada ao destino final deve ocorrer na data da partida (a permanência final pode avançar o dia). */
public class MesmoDia implements RegraValidacao {

    @Override
    public void verificar(ContextoValidacao ctx, ResultadoValidacao r) {
        ctx.trajetoria().chegadaFinal().ifPresent(chegada -> {
            if (!chegada.toLocalDate().equals(ctx.plano().partidaPrevista().toLocalDate())) {
                r.adicionar("DATA_DIFERENTE", "O voo deve iniciar e terminar no mesmo dia: partida "
                        + RegraValidacao.formatar(ctx.plano().partidaPrevista()) + ", chegada ao destino final "
                        + RegraValidacao.formatar(chegada), null);
            }
        });
    }
}
