package br.com.planosdevoo.adapters.in.web;

import br.com.planosdevoo.adapters.in.web.dto.DisponibilidadeResponses.AltitudesResponse;
import br.com.planosdevoo.adapters.in.web.dto.DisponibilidadeResponses.VagasResponse;
import br.com.planosdevoo.application.service.DisponibilidadeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/disponibilidade")
@Tag(name = "Disponibilidade", description = "Situação dos recursos no momento da consulta; não reserva nada")
public class DisponibilidadeController {

    private final DisponibilidadeService disponibilidade;

    public DisponibilidadeController(DisponibilidadeService disponibilidade) {
        this.disponibilidade = disponibilidade;
    }

    @GetMapping("/aerovias/{id}/altitudes")
    @Operation(summary = "Altitudes livres de uma aerovia em todos os slots do período [inicio, fim)")
    public AltitudesResponse altitudes(
            @PathVariable String id,
            @Parameter(example = "2026-12-01T08:00") @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime inicio,
            @Parameter(example = "2026-12-01T10:00") @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fim) {
        return AltitudesResponse.de(disponibilidade.altitudes(id, inicio, fim));
    }

    @GetMapping("/aeroportos/{codigo}/vagas")
    @Operation(summary = "Vagas livres de um aeroporto em todos os slots do período [inicio, fim)")
    public VagasResponse vagas(
            @PathVariable String codigo,
            @Parameter(example = "2026-12-01T10:00") @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime inicio,
            @Parameter(example = "2026-12-01T12:00") @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fim) {
        return VagasResponse.de(disponibilidade.vagas(codigo, inicio, fim));
    }
}
