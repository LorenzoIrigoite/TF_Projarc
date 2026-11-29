package br.com.planosdevoo.domain.validacao.regras;

import br.com.planosdevoo.domain.rede.Aerovia;
import br.com.planosdevoo.domain.trajetoria.TrechoCalculado;
import br.com.planosdevoo.domain.validacao.ContextoValidacao;
import br.com.planosdevoo.domain.validacao.RegraValidacao;
import br.com.planosdevoo.domain.validacao.ResultadoValidacao;

import java.util.List;

/** Origem da 1ª aerovia = origem do plano; destino de cada uma = origem da seguinte; última = destino. */
public class ContinuidadePercurso implements RegraValidacao {

    @Override
    public void verificar(ContextoValidacao ctx, ResultadoValidacao r) {
        List<TrechoCalculado> trechos = ctx.trajetoria().trechos();
        Aerovia primeira = trechos.getFirst().aerovia();
        if (!primeira.origem().equals(ctx.plano().origem())) {
            r.adicionar("ORIGEM_INCOMPATIVEL", "A aerovia " + primeira.id() + " parte de " + primeira.origem()
                    + ", mas o plano parte de " + ctx.plano().origem(), 1);
        }
        for (int i = 1; i < trechos.size(); i++) {
            Aerovia anterior = trechos.get(i - 1).aerovia();
            Aerovia atual = trechos.get(i).aerovia();
            if (!anterior.destino().equals(atual.origem())) {
                r.adicionar("PERCURSO_DESCONTINUO", "A aerovia " + atual.id() + " parte de " + atual.origem()
                        + ", mas a aerovia anterior " + anterior.id() + " termina em " + anterior.destino(), i + 1);
            }
        }
        TrechoCalculado ultimo = trechos.getLast();
        if (!ultimo.aerovia().destino().equals(ctx.plano().destino())) {
            r.adicionar("DESTINO_INCOMPATIVEL", "A última aerovia " + ultimo.aerovia().id() + " termina em "
                    + ultimo.aerovia().destino() + ", mas o destino do plano é " + ctx.plano().destino(), ultimo.ordem());
        }
    }
}
