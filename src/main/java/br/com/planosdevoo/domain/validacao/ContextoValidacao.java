package br.com.planosdevoo.domain.validacao;

import br.com.planosdevoo.domain.frota.Aeronave;
import br.com.planosdevoo.domain.plano.PlanoDeVoo;
import br.com.planosdevoo.domain.rede.Aeroporto;
import br.com.planosdevoo.domain.rede.Aerovia;
import br.com.planosdevoo.domain.reserva.ConsultaOcupacao;
import br.com.planosdevoo.domain.trajetoria.Trajetoria;

import java.util.Map;

/** Tudo o que as regras precisam para avaliar um plano, incluindo a ocupação atual dos recursos. */
public record ContextoValidacao(PlanoDeVoo plano, Aeronave aeronave, Map<String, Aerovia> aerovias,
                                Map<String, Aeroporto> aeroportos, Trajetoria trajetoria,
                                ConsultaOcupacao ocupacao) {
}
