package br.com.planosdevoo.domain.validacao;

import br.com.planosdevoo.domain.Altitude;
import br.com.planosdevoo.domain.frota.Aeronave;
import br.com.planosdevoo.domain.plano.PlanoDeVoo;
import br.com.planosdevoo.domain.plano.Trecho;
import br.com.planosdevoo.domain.reserva.ConsultaOcupacao;
import br.com.planosdevoo.domain.tempo.Intervalo;
import br.com.planosdevoo.domain.tempo.Slot;
import br.com.planosdevoo.domain.trajetoria.Trajetoria;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static br.com.planosdevoo.domain.Fixtures.*;
import static org.assertj.core.api.Assertions.assertThat;

class ValidadorPlanoTest {

    /** Ocupação em memória: chaves "R1|30000|2026-12-01T12:00" e "CWB|2|2026-12-01T13:00". */
    static class OcupacaoFalsa implements ConsultaOcupacao {
        final Set<String> ocupados = new HashSet<>();
        int consultas;

        OcupacaoFalsa altitude(String aerovia, int pes, LocalDateTime slot) {
            ocupados.add(aerovia + "|" + pes + "|" + slot);
            return this;
        }

        OcupacaoFalsa vaga(String aeroporto, int vaga, LocalDateTime slot) {
            ocupados.add(aeroporto + "|" + vaga + "|" + slot);
            return this;
        }

        @Override
        public Set<Slot> slotsOcupadosAltitude(String aeroviaId, Altitude altitude, Intervalo periodo) {
            consultas++;
            return Slot.cobrindo(periodo).stream()
                    .filter(s -> ocupados.contains(aeroviaId + "|" + altitude.pes() + "|" + s.inicio()))
                    .collect(Collectors.toSet());
        }

        @Override
        public Set<Slot> slotsOcupadosVaga(String codigoAeroporto, int numeroVaga, Intervalo periodo) {
            consultas++;
            return Slot.cobrindo(periodo).stream()
                    .filter(s -> ocupados.contains(codigoAeroporto + "|" + numeroVaga + "|" + s.inicio()))
                    .collect(Collectors.toSet());
        }
    }

    @Test
    void disponibilidadeConsultaCadaRecursoUmaVezPorTrechoENaoUmaVezPorSlot() {
        OcupacaoFalsa ocupacao = new OcupacaoFalsa();
        // permanência de 600 min = 11 slots de vaga; deve gerar 1 consulta de altitude + 1 de vaga
        validar(PR_PAX, "FLN", "POA", em(18, 30), List.of(trecho("R8", 29000, em(18, 30), pouso(2, 600))), ocupacao);
        assertThat(ocupacao.consultas).isEqualTo(2);
    }

    private final ValidadorPlano validador = ValidadorPlano.padrao();

    private ResultadoValidacao validar(Aeronave aeronave, String origem, String destino, LocalDateTime partida,
                                       List<Trecho> trechos, ConsultaOcupacao ocupacao) {
        PlanoDeVoo plano = PlanoDeVoo.novo(1L, aeronave.prefixo(), origem, destino, partida);
        plano.definirPercurso(trechos);
        Trajetoria trajetoria = Trajetoria.calcular(plano, aeronave, AEROVIAS);
        return validador.validar(new ContextoValidacao(plano, aeronave, AEROVIAS, AEROPORTOS, trajetoria, ocupacao));
    }

    private ResultadoValidacao validar(Aeronave aeronave, String origem, String destino, LocalDateTime partida,
                                       List<Trecho> trechos) {
        return validar(aeronave, origem, destino, partida, trechos, new OcupacaoFalsa());
    }

    /** POA ──R1 (sobrevoo FLN)──> FLN ──R4──> CWB (pouso vaga 2, 60 min). */
    private static List<Trecho> percursoValido() {
        return List.of(
                trecho("R1", 30000, em(12, 0), sobrevoo()),
                trecho("R4", 30000, em(12, 28), pouso(2, 60)));
    }

    private static List<String> codigos(ResultadoValidacao r) {
        return r.violacoes().stream().map(Violacao::codigo).toList();
    }

    @Test
    void planoCoerenteEhValido() {
        ResultadoValidacao r = validar(PR_PAS, "POA", "CWB", em(12, 0), percursoValido());
        assertThat(r.violacoes()).isEmpty();
        assertThat(r.valido()).isTrue();
    }

    @Test
    void percursoVazioReportaSomenteEssaViolacao() {
        ResultadoValidacao r = validar(PR_PAS, "POA", "CWB", em(12, 0), List.of());
        assertThat(codigos(r)).containsExactly("PERCURSO_VAZIO");
    }

    @Test
    void destinoDaUltimaAeroviaDiferenteDoDestinoDoPlano() {
        ResultadoValidacao r = validar(PR_PAS, "POA", "CWB", em(12, 0),
                List.of(trecho("R2", 30000, em(12, 0), pouso(1, 30))));
        assertThat(codigos(r)).containsExactly("DESTINO_INCOMPATIVEL");
    }

    @Test
    void origemDaPrimeiraAeroviaDiferenteDaOrigemDoPlano() {
        ResultadoValidacao r = validar(PR_PAS, "FLN", "CWB", em(12, 0), percursoValido());
        assertThat(codigos(r)).containsExactly("ORIGEM_INCOMPATIVEL");
    }

    @Test
    void aeroviasConsecutivasPrecisamSerContinuas() {
        ResultadoValidacao r = validar(PR_PAS, "POA", "GRU", em(12, 0), List.of(
                trecho("R1", 30000, em(12, 0), sobrevoo()),
                trecho("R6", 30000, em(12, 28), pouso(1, 30))));
        assertThat(codigos(r)).containsExactly("PERCURSO_DESCONTINUO");
        assertThat(r.violacoes().get(0).trecho()).isEqualTo(2);
    }

    @Test
    void entradaAposSobrevooDiferenteDaChegadaCalculada() {
        ResultadoValidacao r = validar(PR_PAS, "POA", "CWB", em(12, 0), List.of(
                trecho("R1", 30000, em(12, 0), sobrevoo()),
                trecho("R4", 30000, em(12, 30), pouso(2, 60))));
        assertThat(codigos(r)).containsExactly("HORARIO_INCOMPATIVEL");
        assertThat(r.violacoes().get(0).trecho()).isEqualTo(2);
        assertThat(r.violacoes().get(0).mensagem()).contains("12:30").contains("12:28");
    }

    @Test
    void entradaAposPousoIntermediarioDeveSomarAPermanencia() {
        ResultadoValidacao r = validar(PT_PAR, "POA", "CWB", em(14, 0), List.of(
                trecho("R1", 26000, em(14, 0), pouso(2, 30)),
                trecho("R4", 26000, em(14, 44), pouso(1, 120))));
        assertThat(codigos(r)).containsExactly("HORARIO_INCOMPATIVEL");

        ResultadoValidacao ok = validar(PT_PAR, "POA", "CWB", em(14, 0), List.of(
                trecho("R1", 26000, em(14, 0), pouso(2, 30)),
                trecho("R4", 26000, em(15, 14), pouso(1, 120))));
        assertThat(ok.violacoes()).isEmpty();
    }

    @Test
    void primeiraEntradaDeveCoincidirComAPartida() {
        ResultadoValidacao r = validar(PR_PAS, "POA", "CWB", em(12, 0), List.of(
                trecho("R1", 30000, em(12, 5), sobrevoo()),
                trecho("R4", 30000, em(12, 33), pouso(2, 60))));
        assertThat(codigos(r)).containsExactly("HORARIO_INCOMPATIVEL");
        assertThat(r.violacoes().get(0).trecho()).isEqualTo(1);
    }

    @Test
    void destinoFinalExigePouso() {
        ResultadoValidacao r = validar(PR_PAS, "POA", "CWB", em(12, 0), List.of(
                trecho("R1", 30000, em(12, 0), sobrevoo()),
                trecho("R4", 30000, em(12, 28), sobrevoo())));
        assertThat(codigos(r)).containsExactly("POUSO_FINAL_OBRIGATORIO");
    }

    @Test
    void vagaPrecisaExistirNoAeroporto() {
        ResultadoValidacao r = validar(PR_PAS, "POA", "CWB", em(12, 0), List.of(
                trecho("R1", 30000, em(12, 0), sobrevoo()),
                trecho("R4", 30000, em(12, 28), pouso(27, 60))));
        assertThat(codigos(r)).containsExactly("VAGA_INEXISTENTE");
    }

    @Test
    void chegadaAoDestinoFinalDeveSerNaDataDaPartida() {
        ResultadoValidacao r = validar(PR_PAS, "POA", "GRU", em(23, 40),
                List.of(trecho("R2", 30000, em(23, 40), pouso(1, 30))));
        assertThat(codigos(r)).containsExactly("DATA_DIFERENTE");
    }

    @Test
    void aeronaveParticularNaoOperaA30MilPes() {
        ResultadoValidacao r = validar(PT_PAR, "POA", "FLN", em(12, 0),
                List.of(trecho("R1", 30000, em(12, 0), pouso(1, 30))));
        assertThat(codigos(r)).containsExactly("RESTRICAO_AERONAVE");
    }

    @Test
    void cargaForaDaJanelaDaMadrugada() {
        ResultadoValidacao r = validar(PR_CRG, "GRU", "POA", em(7, 0),
                List.of(trecho("R3", 25000, em(7, 0), pouso(1, 30))));
        assertThat(codigos(r)).containsExactly("RESTRICAO_AERONAVE");
    }

    @Test
    void trechoAlemDe85PorCentoDaAutonomia() {
        ResultadoValidacao r = validar(PT_CUR, "POA", "FLN", em(12, 0),
                List.of(trecho("R1", 25000, em(12, 0), pouso(1, 30))));
        assertThat(codigos(r)).containsExactly("AUTONOMIA_EXCEDIDA");
    }

    @Test
    void sobrevooAcumulaDistanciaEPousoReabastece() {
        // FLN ─R4(245)─> CWB ─R5(245)─> FLN; alcance seguro do PT-CUR = 340 km
        ResultadoValidacao comSobrevoo = validar(PT_CUR, "FLN", "FLN", em(12, 0), List.of(
                trecho("R4", 25000, em(12, 0), sobrevoo()),
                trecho("R5", 25000, em(12, 37), pouso(1, 30))));
        assertThat(codigos(comSobrevoo)).containsExactly("AUTONOMIA_EXCEDIDA");
        assertThat(comSobrevoo.violacoes().get(0).trecho()).isEqualTo(2);

        ResultadoValidacao comPouso = validar(PT_CUR, "FLN", "FLN", em(12, 0), List.of(
                trecho("R4", 25000, em(12, 0), pouso(1, 30)),
                trecho("R5", 25000, em(13, 7), pouso(1, 30))));
        assertThat(comPouso.violacoes()).isEmpty();
    }

    @Test
    void altitudeOcupadaEmAlgumSlotDoTrecho() {
        ResultadoValidacao r = validar(PR_PAS, "POA", "CWB", em(12, 0), percursoValido(),
                new OcupacaoFalsa().altitude("R1", 30000, em(12, 0)));
        assertThat(codigos(r)).containsExactly("ALTITUDE_INDISPONIVEL");
        assertThat(r.violacoes().get(0).trecho()).isEqualTo(1);
    }

    @Test
    void vagaOcupadaEmAlgumSlotDaPermanencia() {
        ResultadoValidacao r = validar(PR_PAS, "POA", "CWB", em(12, 0), percursoValido(),
                new OcupacaoFalsa().vaga("CWB", 2, em(13, 0)));
        assertThat(codigos(r)).containsExactly("VAGA_INDISPONIVEL");
    }

    @Test
    void conflitoInternoDoProprioPlanoNaMesmaAltitudeESlot() {
        ResultadoValidacao r = validar(PR_PAX, "POA", "FLN", em(12, 0), List.of(
                trecho("R1", 30000, em(12, 0), pouso(1, 5)),
                trecho("R8", 30000, em(12, 31), sobrevoo()),
                trecho("R1", 30000, em(12, 57), pouso(1, 30))));
        assertThat(codigos(r)).containsExactly("ALTITUDE_INDISPONIVEL");
        assertThat(r.violacoes().get(0).trecho()).isEqualTo(3);
    }

    @Test
    void todasAsViolacoesSaoAcumuladas() {
        ResultadoValidacao r = validar(PT_PAR, "POA", "FLN", em(12, 0),
                List.of(trecho("R1", 30000, em(12, 0), sobrevoo())));
        assertThat(codigos(r)).containsExactlyInAnyOrder("POUSO_FINAL_OBRIGATORIO", "RESTRICAO_AERONAVE");
        assertThat(r.valido()).isFalse();
    }
}
