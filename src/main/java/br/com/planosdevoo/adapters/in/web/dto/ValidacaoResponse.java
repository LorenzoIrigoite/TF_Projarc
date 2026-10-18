package br.com.planosdevoo.adapters.in.web.dto;

import br.com.planosdevoo.application.service.ResultadoValidacaoPlano;
import br.com.planosdevoo.domain.validacao.Violacao;

import java.util.List;

/** Resultado da validação (sem efeitos: não altera a situação nem reserva recursos). */
public record ValidacaoResponse(long planoId, boolean valido, List<Violacao> violacoes, PlanoResponse plano) {

    public static ValidacaoResponse de(ResultadoValidacaoPlano r) {
        return new ValidacaoResponse(r.detalhe().plano().id(), r.resultado().valido(), r.resultado().violacoes(),
                PlanoResponse.de(r.detalhe()));
    }
}
