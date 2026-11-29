package br.com.planosdevoo.adapters.out.memory;

import br.com.planosdevoo.domain.rede.Aeroporto;
import br.com.planosdevoo.domain.rede.Aerovia;

import java.util.List;

/** Malha POA/FLN/CWB/GRU e R1–R8, equivalente à seed histórica de V2. */
final class MalhaInicial {

    static List<Aeroporto> aeroportos() {
        return List.of(
                new Aeroporto("POA", "Aeroporto Internacional Salgado Filho - Porto Alegre", 41),
                new Aeroporto("FLN", "Aeroporto Internacional de Florianópolis/Hercílio Luz", 16),
                new Aeroporto("CWB", "Aeroporto Internacional Afonso Pena - Curitiba", 26),
                new Aeroporto("GRU", "Aeroporto Internacional de São Paulo/Guarulhos", 115));
    }

    static List<Aerovia> aerovias() {
        return List.of(
                new Aerovia("R1", "POA", "FLN", 363),
                new Aerovia("R2", "POA", "GRU", 865),
                new Aerovia("R3", "GRU", "POA", 865),
                new Aerovia("R4", "FLN", "CWB", 245),
                new Aerovia("R5", "CWB", "FLN", 245),
                new Aerovia("R6", "CWB", "GRU", 360),
                new Aerovia("R7", "GRU", "CWB", 360),
                new Aerovia("R8", "FLN", "POA", 363));
    }

    private MalhaInicial() {
    }
}
