package br.com.planosdevoo.domain.validacao.regras;

import br.com.planosdevoo.domain.validacao.ContextoValidacao;
import br.com.planosdevoo.domain.validacao.RegraValidacao;
import br.com.planosdevoo.domain.validacao.ResultadoValidacao;

public class PercursoNaoVazio implements RegraValidacao {

    @Override
    public void verificar(ContextoValidacao ctx, ResultadoValidacao r) {
        if (ctx.plano().trechos().isEmpty()) {
            r.adicionar("PERCURSO_VAZIO", "O percurso deve possuir ao menos um trecho", null);
        }
    }
}
