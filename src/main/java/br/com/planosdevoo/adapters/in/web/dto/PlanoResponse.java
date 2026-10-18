package br.com.planosdevoo.adapters.in.web.dto;

import br.com.planosdevoo.application.service.PlanoDetalhado;
import br.com.planosdevoo.domain.plano.PlanoDeVoo;
import br.com.planosdevoo.domain.plano.Pouso;
import br.com.planosdevoo.domain.plano.SituacaoPlano;
import br.com.planosdevoo.domain.rede.Aeroporto;
import br.com.planosdevoo.domain.trajetoria.TrechoCalculado;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;

public record PlanoResponse(long id, long pilotoId, String aeronave, String origem, String destino,
                            LocalDateTime partida,
                            @Schema(description = "Chegada calculada ao destino final (nula sem percurso)")
                            LocalDateTime chegadaPrevista,
                            SituacaoPlano situacao, List<TrechoResponse> trechos) {

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record TrechoResponse(int ordem, String aeroviaId, String origem, String destino, int distanciaKm,
                                 int altitude, LocalDateTime entrada,
                                 @Schema(description = "Entrada exigida pelo percurso (partida, chegada anterior ou chegada + permanência)")
                                 LocalDateTime entradaEsperada,
                                 int duracaoMinutos,
                                 @Schema(description = "Chegada calculada = entrada + distância / velocidade de cruzeiro")
                                 LocalDateTime chegada,
                                 String passagem, String vaga, Integer numeroVaga, Integer permanenciaMinutos,
                                 @Schema(description = "Saída do aeroporto (chegada + permanência no pouso)")
                                 LocalDateTime saida) {

        static TrechoResponse de(TrechoCalculado t) {
            Pouso pouso = t.trecho().passagem() instanceof Pouso p ? p : null;
            return new TrechoResponse(t.ordem(), t.aerovia().id(), t.aerovia().origem(), t.aerovia().destino(),
                    t.aerovia().distanciaKm(), t.trecho().altitude().pes(), t.trecho().entradaPrevista(),
                    t.entradaEsperada(), t.duracaoMinutos(), t.chegadaCalculada(),
                    pouso != null ? "POUSO" : "SOBREVOO",
                    pouso != null ? Aeroporto.rotuloVaga(t.aerovia().destino(), pouso.numeroVaga()) : null,
                    pouso != null ? pouso.numeroVaga() : null,
                    pouso != null ? pouso.permanenciaMinutos() : null,
                    t.saida());
        }
    }

    public static PlanoResponse de(PlanoDetalhado detalhe) {
        PlanoDeVoo p = detalhe.plano();
        return new PlanoResponse(p.id(), p.pilotoId(), p.prefixoAeronave(), p.origem(), p.destino(), p.partidaPrevista(),
                detalhe.trajetoria().chegadaFinal().orElse(null), p.situacao(),
                detalhe.trajetoria().trechos().stream().map(TrechoResponse::de).toList());
    }
}
