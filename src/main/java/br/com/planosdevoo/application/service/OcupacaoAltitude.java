package br.com.planosdevoo.application.service;

import br.com.planosdevoo.domain.Altitude;
import br.com.planosdevoo.domain.tempo.Slot;

import java.util.List;

/** Altitude ocupada em um ou mais slots do período, e os planos que a reservaram. */
public record OcupacaoAltitude(Altitude altitude, List<Slot> slots, List<Long> planos) {
}
