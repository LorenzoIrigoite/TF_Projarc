package br.com.planosdevoo.domain.validacao.regras;

import br.com.planosdevoo.domain.plano.Pouso;
import br.com.planosdevoo.domain.rede.Aeroporto;
import br.com.planosdevoo.domain.tempo.Slot;
import br.com.planosdevoo.domain.trajetoria.TrechoCalculado;
import br.com.planosdevoo.domain.validacao.ContextoValidacao;
import br.com.planosdevoo.domain.validacao.RegraValidacao;
import br.com.planosdevoo.domain.validacao.ResultadoValidacao;

import java.util.HashSet;
import java.util.Set;

/**
 * A vaga de cada pouso deve estar livre em todos os slots da permanência, considerando as reservas
 * atuais e os demais pousos do próprio plano.
 */
public class DisponibilidadeVaga implements RegraValidacao {

    @Override
    public void verificar(ContextoValidacao ctx, ResultadoValidacao r) {
        Set<String> usadasNoPlano = new HashSet<>();
        for (TrechoCalculado t : ctx.trajetoria().trechos()) {
            if (!(t.trecho().passagem() instanceof Pouso pouso)) {
                continue;
            }
            String aeroporto = t.aerovia().destino();
            Set<Slot> reservados = ctx.ocupacao().slotsOcupadosVaga(aeroporto, pouso.numeroVaga(), t.permanencia().orElseThrow());
            for (Slot slot : Slot.cobrindo(t.permanencia().orElseThrow())) {
                boolean conflitoInterno = !usadasNoPlano.add(aeroporto + "|" + pouso.numeroVaga() + "|" + slot.inicio());
                if (conflitoInterno || reservados.contains(slot)) {
                    r.adicionar("VAGA_INDISPONIVEL", "Vaga " + Aeroporto.rotuloVaga(aeroporto, pouso.numeroVaga())
                            + " indisponível no slot " + RegraValidacao.formatar(slot.inicio()) + "–" + slot.fim().toLocalTime()
                            + (conflitoInterno ? " (já usada por outro pouso deste plano)" : ""), t.ordem());
                }
            }
        }
    }
}
