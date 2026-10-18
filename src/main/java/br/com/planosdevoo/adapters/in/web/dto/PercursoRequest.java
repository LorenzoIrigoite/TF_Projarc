package br.com.planosdevoo.adapters.in.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/** Percurso completo: sequência ordenada de trechos (substitui o percurso atual). */
public record PercursoRequest(@NotNull List<@Valid @NotNull TrechoRequest> trechos) {
}
