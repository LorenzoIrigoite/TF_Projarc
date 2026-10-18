package br.com.planosdevoo.domain.validacao.regras;

import br.com.planosdevoo.domain.frota.Aeronave;
import br.com.planosdevoo.domain.trajetoria.TrechoCalculado;
import br.com.planosdevoo.domain.validacao.ContextoValidacao;
import br.com.planosdevoo.domain.validacao.RegraValidacao;
import br.com.planosdevoo.domain.validacao.ResultadoValidacao;

/** Distância desde o último abastecimento ≤ 85% da autonomia; sobrevoo acumula, pouso reabastece. */
public class Autonomia implements RegraValidacao {

    @Override
    public void verificar(ContextoValidacao ctx, ResultadoValidacao r) {
        Aeronave aeronave = ctx.aeronave();
        int acumulada = 0;
        for (TrechoCalculado t : ctx.trajetoria().trechos()) {
            acumulada += t.aerovia().distanciaKm();
            if (!aeronave.dentroDaAutonomia(acumulada)) {
                r.adicionar("AUTONOMIA_EXCEDIDA", "Distância de " + acumulada + " km desde o último abastecimento excede "
                        + aeronave.alcanceSeguroKm() + " km (85% da autonomia de " + aeronave.autonomiaKm() + " km)", t.ordem());
            }
            if (t.pouso()) {
                acumulada = 0;
            }
        }
    }
}
