package br.com.planosdevoo.domain;

import br.com.planosdevoo.domain.frota.Aeronave;
import br.com.planosdevoo.domain.frota.AeronaveComercialCarga;
import br.com.planosdevoo.domain.frota.AeronaveComercialPassageiros;
import br.com.planosdevoo.domain.frota.AeronaveParticular;
import br.com.planosdevoo.domain.plano.Passagem;
import br.com.planosdevoo.domain.plano.Pouso;
import br.com.planosdevoo.domain.plano.Sobrevoo;
import br.com.planosdevoo.domain.plano.Trecho;
import br.com.planosdevoo.domain.rede.Aeroporto;
import br.com.planosdevoo.domain.rede.Aerovia;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Malha aérea e frota iniciais do enunciado, para testes de domínio. */
public final class Fixtures {

    public static final Map<String, Aeroporto> AEROPORTOS = Stream.of(
            new Aeroporto("POA", "Salgado Filho", 41),
            new Aeroporto("FLN", "Hercílio Luz", 16),
            new Aeroporto("CWB", "Afonso Pena", 26),
            new Aeroporto("GRU", "Guarulhos", 115)
    ).collect(Collectors.toMap(Aeroporto::codigo, Function.identity()));

    public static final Map<String, Aerovia> AEROVIAS = Stream.of(
            new Aerovia("R1", "POA", "FLN", 363),
            new Aerovia("R2", "POA", "GRU", 865),
            new Aerovia("R3", "GRU", "POA", 865),
            new Aerovia("R4", "FLN", "CWB", 245),
            new Aerovia("R5", "CWB", "FLN", 245),
            new Aerovia("R6", "CWB", "GRU", 360),
            new Aerovia("R7", "GRU", "CWB", 360),
            new Aerovia("R8", "FLN", "POA", 363)
    ).collect(Collectors.toMap(Aerovia::id, Function.identity()));

    public static final Aeronave PT_PAR = new AeronaveParticular("PT-PAR", 500, 1500, "AeroManutenção Sul");
    public static final Aeronave PT_CUR = new AeronaveParticular("PT-CUR", 400, 400, "Oficina Curta");
    public static final Aeronave PR_PAX = new AeronaveComercialPassageiros("PR-PAX", 850, 3000, "Voa Sul", 180);
    public static final Aeronave PR_PAS = new AeronaveComercialPassageiros("PR-PAS", 800, 1200, "Céu Azul", 120);
    public static final Aeronave PR_CRG = new AeronaveComercialCarga("PR-CRG", 750, 2500, "TransCarga", 20);

    public static LocalDateTime em(int hora, int minuto) {
        return LocalDateTime.of(2026, 12, 1, hora, minuto);
    }

    public static Trecho trecho(String aerovia, int altitude, LocalDateTime entrada, Passagem passagem) {
        return new Trecho(aerovia, new Altitude(altitude), entrada, passagem);
    }

    public static Sobrevoo sobrevoo() {
        return new Sobrevoo();
    }

    public static Pouso pouso(int vaga, int minutos) {
        return new Pouso(vaga, minutos);
    }

    private Fixtures() {
    }
}
