package br.com.planosdevoo.adapters.in.web.dto;

import br.com.planosdevoo.domain.rede.Aeroporto;
import br.com.planosdevoo.domain.reserva.ReservasPlano;

import java.time.LocalDateTime;
import java.util.List;

public record ReservasResponse(List<ReservaAltitudeResponse> altitudes, List<ReservaVagaResponse> vagas) {

    public record ReservaAltitudeResponse(String aeroviaId, int altitude, LocalDateTime slotInicio, LocalDateTime slotFim) {
    }

    public record ReservaVagaResponse(String aeroporto, String vaga, int numeroVaga, LocalDateTime slotInicio,
                                      LocalDateTime slotFim) {
    }

    public static ReservasResponse de(ReservasPlano r) {
        return new ReservasResponse(
                r.altitudes().stream().map(a -> new ReservaAltitudeResponse(a.aeroviaId(), a.altitude().pes(),
                        a.slot().inicio(), a.slot().fim())).toList(),
                r.vagas().stream().map(v -> new ReservaVagaResponse(v.codigoAeroporto(),
                        Aeroporto.rotuloVaga(v.codigoAeroporto(), v.numeroVaga()), v.numeroVaga(),
                        v.slot().inicio(), v.slot().fim())).toList());
    }
}
