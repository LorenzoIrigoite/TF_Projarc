package br.com.planosdevoo.domain.frota;

import br.com.planosdevoo.domain.Altitude;
import br.com.planosdevoo.domain.tempo.Intervalo;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;

/**
 * Exige que todo o uso da aerovia esteja dentro da janela [inicio, fim) do dia em que o uso começa.
 * Ex.: carga só entre 00:00 (inclusive) e 06:00 (exclusive).
 */
public record JanelaHoraria(LocalTime inicio, LocalTime fim) implements RestricaoOperacao {

    @Override
    public Optional<String> verificar(Altitude altitude, Intervalo usoAerovia) {
        LocalDateTime dia = usoAerovia.inicio().toLocalDate().atStartOfDay();
        Intervalo janela = new Intervalo(dia.with(inicio), dia.with(fim));
        if (usoAerovia.contidoEm(janela)) {
            return Optional.empty();
        }
        return Optional.of("Uso da aerovia de " + usoAerovia.inicio().toLocalTime() + " a " + usoAerovia.fim().toLocalTime()
                + " fora da janela permitida [" + inicio + ", " + fim + ")");
    }
}
