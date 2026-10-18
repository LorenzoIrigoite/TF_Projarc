package br.com.planosdevoo.application.service;

import br.com.planosdevoo.domain.Altitude;
import br.com.planosdevoo.domain.tempo.Intervalo;
import br.com.planosdevoo.domain.tempo.Slot;

import java.util.List;

/**
 * Situação das altitudes de uma aerovia no período, no momento da consulta.
 *
 * @param altitudesLivres altitudes livres em todos os slots do período
 */
public record DisponibilidadeAltitudes(String aeroviaId, Intervalo periodo, List<Slot> slots,
                                       List<Altitude> altitudesLivres, List<OcupacaoAltitude> ocupadas) {
}
