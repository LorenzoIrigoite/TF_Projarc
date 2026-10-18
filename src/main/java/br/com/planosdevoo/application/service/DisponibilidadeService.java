package br.com.planosdevoo.application.service;

import br.com.planosdevoo.application.port.out.ReservaRepository;
import br.com.planosdevoo.domain.Altitude;
import br.com.planosdevoo.domain.rede.Aeroporto;
import br.com.planosdevoo.domain.reserva.ReservaAltitude;
import br.com.planosdevoo.domain.reserva.ReservaVaga;
import br.com.planosdevoo.domain.tempo.Intervalo;
import br.com.planosdevoo.domain.tempo.Slot;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.IntStream;

import static java.util.stream.Collectors.groupingBy;

/** Consulta de disponibilidade: retrato do momento, sem reservar recursos. */
@Service
public class DisponibilidadeService {

    private final RedeAereaService rede;
    private final ReservaRepository reservas;

    public DisponibilidadeService(RedeAereaService rede, ReservaRepository reservas) {
        this.rede = rede;
        this.reservas = reservas;
    }

    public DisponibilidadeAltitudes altitudes(String aeroviaId, LocalDateTime inicio, LocalDateTime fim) {
        Intervalo periodo = new Intervalo(inicio, fim);
        rede.buscarAerovia(aeroviaId);
        List<Slot> slots = Slot.cobrindo(periodo);
        Map<Altitude, List<ReservaAltitude>> porAltitude = new TreeMap<>(reservas
                .altitudesOcupadas(aeroviaId, slots.getFirst().inicio(), slots.getLast().fim())
                .stream().collect(groupingBy(ReservaAltitude::altitude)));

        List<Altitude> livres = Altitude.todas().stream().filter(a -> !porAltitude.containsKey(a)).toList();
        List<OcupacaoAltitude> ocupadas = porAltitude.entrySet().stream()
                .map(e -> new OcupacaoAltitude(e.getKey(),
                        e.getValue().stream().map(ReservaAltitude::slot).toList(),
                        e.getValue().stream().map(ReservaAltitude::planoId).distinct().toList()))
                .toList();
        return new DisponibilidadeAltitudes(aeroviaId, periodo, slots, livres, ocupadas);
    }

    public DisponibilidadeVagas vagas(String codigoAeroporto, LocalDateTime inicio, LocalDateTime fim) {
        Intervalo periodo = new Intervalo(inicio, fim);
        Aeroporto aeroporto = rede.buscarAeroporto(codigoAeroporto);
        List<Slot> slots = Slot.cobrindo(periodo);
        Map<Integer, List<ReservaVaga>> porVaga = new TreeMap<>(reservas
                .vagasOcupadas(codigoAeroporto, slots.getFirst().inicio(), slots.getLast().fim())
                .stream().collect(groupingBy(ReservaVaga::numeroVaga)));

        List<Integer> livres = IntStream.rangeClosed(1, aeroporto.quantidadeVagas())
                .filter(v -> !porVaga.containsKey(v)).boxed().toList();
        List<OcupacaoVaga> ocupadas = porVaga.entrySet().stream()
                .map(e -> new OcupacaoVaga(e.getKey(), aeroporto.rotuloVaga(e.getKey()),
                        e.getValue().stream().map(ReservaVaga::slot).toList(),
                        e.getValue().stream().map(ReservaVaga::planoId).distinct().toList()))
                .toList();
        return new DisponibilidadeVagas(codigoAeroporto, periodo, slots, aeroporto.quantidadeVagas(), livres, ocupadas);
    }
}
