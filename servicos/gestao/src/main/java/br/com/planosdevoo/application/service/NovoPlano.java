package br.com.planosdevoo.application.service;

import java.time.LocalDateTime;

/** Dados básicos para criar ou alterar um plano de voo. */
public record NovoPlano(long pilotoId, String prefixoAeronave, String origem, String destino, LocalDateTime partida) {
}
