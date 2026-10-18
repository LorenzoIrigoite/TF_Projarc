package br.com.planosdevoo.adapters.in.web.dto;

import br.com.planosdevoo.application.service.DisponibilidadeAltitudes;
import br.com.planosdevoo.application.service.DisponibilidadeVagas;
import br.com.planosdevoo.domain.Altitude;
import br.com.planosdevoo.domain.tempo.Slot;

import java.time.LocalDateTime;
import java.util.List;

/** Respostas das consultas de disponibilidade (retrato do momento; nada é reservado). */
public final class DisponibilidadeResponses {

    public record SlotResponse(LocalDateTime inicio, LocalDateTime fim) {
        static List<SlotResponse> de(List<Slot> slots) {
            return slots.stream().map(s -> new SlotResponse(s.inicio(), s.fim())).toList();
        }
    }

    public record AltitudeOcupadaResponse(int altitude, List<SlotResponse> slots, List<Long> planos) {
    }

    public record AltitudesResponse(String aeroviaId, LocalDateTime inicio, LocalDateTime fim, List<SlotResponse> slots,
                                    List<Integer> altitudesLivres, List<AltitudeOcupadaResponse> ocupadas) {

        public static AltitudesResponse de(DisponibilidadeAltitudes d) {
            return new AltitudesResponse(d.aeroviaId(), d.periodo().inicio(), d.periodo().fim(), SlotResponse.de(d.slots()),
                    d.altitudesLivres().stream().map(Altitude::pes).toList(),
                    d.ocupadas().stream().map(o -> new AltitudeOcupadaResponse(o.altitude().pes(),
                            SlotResponse.de(o.slots()), o.planos())).toList());
        }
    }

    public record VagaOcupadaResponse(int numeroVaga, String vaga, List<SlotResponse> slots, List<Long> planos) {
    }

    public record VagasResponse(String aeroporto, LocalDateTime inicio, LocalDateTime fim, List<SlotResponse> slots,
                                int totalVagas, int totalLivres, List<Integer> vagasLivres,
                                List<VagaOcupadaResponse> ocupadas) {

        public static VagasResponse de(DisponibilidadeVagas d) {
            return new VagasResponse(d.codigoAeroporto(), d.periodo().inicio(), d.periodo().fim(), SlotResponse.de(d.slots()),
                    d.totalVagas(), d.vagasLivres().size(), d.vagasLivres(),
                    d.ocupadas().stream().map(o -> new VagaOcupadaResponse(o.numeroVaga(), o.rotulo(),
                            SlotResponse.de(o.slots()), o.planos())).toList());
        }
    }

    private DisponibilidadeResponses() {
    }
}
