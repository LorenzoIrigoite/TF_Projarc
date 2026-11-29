package br.com.planosdevoo.application.service;

import br.com.planosdevoo.domain.tempo.Slot;

import java.util.List;

/** Vaga ocupada em um ou mais slots do período, e os planos que a reservaram. */
public record OcupacaoVaga(int numeroVaga, String rotulo, List<Slot> slots, List<Long> planos) {
}
