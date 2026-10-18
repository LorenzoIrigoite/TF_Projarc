package br.com.planosdevoo.domain.validacao.regras;

import br.com.planosdevoo.domain.tempo.Slot;
import br.com.planosdevoo.domain.trajetoria.TrechoCalculado;
import br.com.planosdevoo.domain.validacao.ContextoValidacao;
import br.com.planosdevoo.domain.validacao.RegraValidacao;
import br.com.planosdevoo.domain.validacao.ResultadoValidacao;

import java.util.HashSet;
import java.util.Set;

/**
 * A altitude de cada trecho deve estar livre na aerovia em todos os slots de uso, considerando as
 * reservas atuais e os demais trechos do próprio plano.
 */
public class DisponibilidadeAltitude implements RegraValidacao {

    @Override
    public void verificar(ContextoValidacao ctx, ResultadoValidacao r) {
        Set<String> usadosNoPlano = new HashSet<>();
        for (TrechoCalculado t : ctx.trajetoria().trechos()) {
            String aerovia = t.aerovia().id();
            for (Slot slot : Slot.cobrindo(t.usoAerovia())) {
                boolean conflitoInterno = !usadosNoPlano.add(aerovia + "|" + t.trecho().altitude().pes() + "|" + slot.inicio());
                if (conflitoInterno || ctx.ocupacao().altitudeOcupada(aerovia, t.trecho().altitude(), slot)) {
                    r.adicionar("ALTITUDE_INDISPONIVEL", "Altitude " + t.trecho().altitude().pes() + " da aerovia " + aerovia
                            + " indisponível no slot " + RegraValidacao.formatar(slot.inicio()) + "–" + slot.fim().toLocalTime()
                            + (conflitoInterno ? " (já usada por outro trecho deste plano)" : ""), t.ordem());
                }
            }
        }
    }
}
