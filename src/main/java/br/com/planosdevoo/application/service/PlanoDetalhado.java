package br.com.planosdevoo.application.service;

import br.com.planosdevoo.domain.plano.PlanoDeVoo;
import br.com.planosdevoo.domain.trajetoria.Trajetoria;

/** Plano acompanhado dos horários calculados pelo sistema. */
public record PlanoDetalhado(PlanoDeVoo plano, Trajetoria trajetoria) {
}
