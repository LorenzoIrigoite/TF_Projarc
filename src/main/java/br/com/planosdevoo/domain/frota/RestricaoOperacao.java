package br.com.planosdevoo.domain.frota;

import br.com.planosdevoo.domain.Altitude;
import br.com.planosdevoo.domain.tempo.Intervalo;

import java.util.Optional;

/**
 * Regra de operação de uma categoria de aeronave (Strategy). Novas regras são novas
 * implementações, associadas às categorias que as utilizam.
 */
public interface RestricaoOperacao {

    /** @return mensagem da violação, ou vazio se a operação é permitida. */
    Optional<String> verificar(Altitude altitude, Intervalo usoAerovia);
}
