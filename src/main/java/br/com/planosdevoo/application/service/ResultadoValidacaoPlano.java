package br.com.planosdevoo.application.service;

import br.com.planosdevoo.domain.validacao.ResultadoValidacao;

public record ResultadoValidacaoPlano(PlanoDetalhado detalhe, ResultadoValidacao resultado) {
}
