package br.com.planosdevoo.domain.validacao.regras;

import br.com.planosdevoo.domain.trajetoria.TrechoCalculado;
import br.com.planosdevoo.domain.validacao.ContextoValidacao;
import br.com.planosdevoo.domain.validacao.RegraValidacao;
import br.com.planosdevoo.domain.validacao.ResultadoValidacao;

public class PousoFinalObrigatorio implements RegraValidacao {

    @Override
    public void verificar(ContextoValidacao ctx, ResultadoValidacao r) {
        TrechoCalculado ultimo = ctx.trajetoria().trechos().getLast();
        if (!ultimo.pouso()) {
            r.adicionar("POUSO_FINAL_OBRIGATORIO", "No destino final deve ocorrer pouso, com vaga e tempo de permanência",
                    ultimo.ordem());
        }
    }
}
