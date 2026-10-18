package br.com.planosdevoo.application.service;

import br.com.planosdevoo.domain.tempo.Intervalo;
import br.com.planosdevoo.domain.tempo.Slot;

import java.util.List;

/**
 * Situação das vagas de um aeroporto no período, no momento da consulta.
 *
 * @param vagasLivres vagas livres em todos os slots do período
 */
public record DisponibilidadeVagas(String codigoAeroporto, Intervalo periodo, List<Slot> slots, int totalVagas,
                                   List<Integer> vagasLivres, List<OcupacaoVaga> ocupadas) {
}
