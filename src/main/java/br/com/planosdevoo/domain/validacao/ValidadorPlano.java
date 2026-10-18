package br.com.planosdevoo.domain.validacao;

import br.com.planosdevoo.domain.validacao.regras.Autonomia;
import br.com.planosdevoo.domain.validacao.regras.ContinuidadePercurso;
import br.com.planosdevoo.domain.validacao.regras.DisponibilidadeAltitude;
import br.com.planosdevoo.domain.validacao.regras.DisponibilidadeVaga;
import br.com.planosdevoo.domain.validacao.regras.HorariosConsistentes;
import br.com.planosdevoo.domain.validacao.regras.MesmoDia;
import br.com.planosdevoo.domain.validacao.regras.PercursoNaoVazio;
import br.com.planosdevoo.domain.validacao.regras.PousoFinalObrigatorio;
import br.com.planosdevoo.domain.validacao.regras.RestricoesAeronave;
import br.com.planosdevoo.domain.validacao.regras.VagaExistente;

import java.util.List;

/** Executa todas as regras e acumula as violações. */
public final class ValidadorPlano {

    private final List<RegraValidacao> regras;

    public ValidadorPlano(List<RegraValidacao> regras) {
        this.regras = List.copyOf(regras);
    }

    /** Regras do enunciado, na ordem em que as violações são apresentadas. */
    public static ValidadorPlano padrao() {
        return new ValidadorPlano(List.of(
                new PercursoNaoVazio(),
                new ContinuidadePercurso(),
                new HorariosConsistentes(),
                new PousoFinalObrigatorio(),
                new VagaExistente(),
                new MesmoDia(),
                new RestricoesAeronave(),
                new Autonomia(),
                new DisponibilidadeAltitude(),
                new DisponibilidadeVaga()));
    }

    public ResultadoValidacao validar(ContextoValidacao contexto) {
        ResultadoValidacao resultado = new ResultadoValidacao();
        if (contexto.plano().trechos().isEmpty()) {
            new PercursoNaoVazio().verificar(contexto, resultado);
            return resultado;
        }
        regras.forEach(regra -> regra.verificar(contexto, resultado));
        return resultado;
    }
}
