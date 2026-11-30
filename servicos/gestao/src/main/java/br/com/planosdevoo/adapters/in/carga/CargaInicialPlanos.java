package br.com.planosdevoo.adapters.in.carga;

import br.com.planosdevoo.application.CadastroIndisponivelException;
import br.com.planosdevoo.application.port.out.AprovacaoEfetivada;
import br.com.planosdevoo.application.service.DadosTrecho;
import br.com.planosdevoo.application.service.NovoPlano;
import br.com.planosdevoo.application.service.PlanoDeVooService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Carga inicial dos planos de demonstração. Executa somente quando não há nenhum plano e usa os
 * próprios casos de uso: as reservas são consequência da aprovação, passando pelas mesmas regras.
 * Pilotos e aeronaves vêm das migrações Flyway. A malha vem das portas
 * {@code AeroportoRepository}/{@code AeroviaRepository} (HTTP ao cadastro-rede em runtime;
 * fake em memória nos testes). O cadastro precisa estar no ar na demo.
 *
 * <p>Data de referência: 2026-12-01 — ocupa as 8 aerovias da malha inicial em horários conhecidos,
 * deixando a maior parte das altitudes e vagas livre.
 *
 * <p>Se o cadastro ainda não estiver no Eureka (subida simultânea dos serviços), a carga inteira é
 * desfeita e repetida após {@code app.carga-inicial.intervalo-tentativas}, até
 * {@code app.carga-inicial.tentativas} vezes, em vez de derrubar a aplicação.
 */
@Component
@ConditionalOnProperty(name = "app.carga-inicial.habilitada", havingValue = "true")
public class CargaInicialPlanos implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(CargaInicialPlanos.class);
    private static final LocalDate REFERENCIA = LocalDate.of(2026, 12, 1);

    private final PlanoDeVooService servico;
    private final Clock relogio;
    private final TransactionTemplate transacao;
    private final int tentativas;
    private final Duration intervalo;

    public CargaInicialPlanos(PlanoDeVooService servico, Clock relogio, PlatformTransactionManager transacoes,
                              @Value("${app.carga-inicial.tentativas:24}") int tentativas,
                              @Value("${app.carga-inicial.intervalo-tentativas:5s}") Duration intervalo) {
        this.servico = servico;
        this.relogio = relogio;
        this.transacao = new TransactionTemplate(transacoes);
        this.tentativas = Math.max(1, tentativas);
        this.intervalo = intervalo;
    }

    @Override
    public void run(ApplicationArguments args) throws InterruptedException {
        for (int tentativa = 1; ; tentativa++) {
            try {
                transacao.executeWithoutResult(status -> carregar());
                return;
            } catch (CadastroIndisponivelException e) {
                if (tentativa >= tentativas) {
                    throw e;
                }
                LOG.warn("Carga inicial: cadastro-rede indisponível (tentativa {}/{}); nova tentativa em {}s",
                        tentativa, tentativas, intervalo.toSeconds());
                Thread.sleep(intervalo.toMillis());
            }
        }
    }

    /** Uma única transação: falha em qualquer plano desfaz a carga inteira. */
    private void carregar() {
        if (servico.existeAlgum()) {
            LOG.info("Carga inicial de planos ignorada: já existem planos na base");
            return;
        }
        LOG.info("Carga inicial de planos para a data de referência {}", REFERENCIA);

        // P1 — passageiros POA → GRU, pouso em GRU
        aprovado(1, "PR-PAX", "POA", "GRU", em(8, 0),
                pouso("R2", 30000, em(8, 0), 1, 60));
        // P2 — passageiros GRU → CWB (sobrevoo) → FLN
        aprovado(2, "PR-PAS", "GRU", "FLN", em(10, 0),
                sobrevoo("R7", 32000, em(10, 0)),
                pouso("R5", 32000, em(10, 27), 1, 45));
        // P3 — particular POA → FLN (pouso intermediário) → CWB
        aprovado(3, "PT-PAR", "POA", "CWB", em(14, 0),
                pouso("R1", 26000, em(14, 0), 2, 30),
                pouso("R4", 26000, em(15, 14), 1, 120));
        // P4 — carga GRU → POA na madrugada
        aprovado(4, "PR-CRG", "GRU", "POA", em(2, 0),
                pouso("R3", 25000, em(2, 0), 1, 240));
        // P5 — carga CWB → GRU na madrugada
        aprovado(1, "PR-CAR", "CWB", "GRU", em(1, 0),
                pouso("R6", 34000, em(1, 0), 2, 60));
        // P6 — passageiros FLN → POA; permanência final avança para o dia seguinte
        aprovado(2, "PR-PAX", "FLN", "POA", em(18, 30),
                pouso("R8", 29000, em(18, 30), 2, 600));
        // P7 — aprovado com partida já ocorrida (voo executado): não pode ser cancelado
        LocalDateTime executado = LocalDateTime.of(2026, 10, 10, 9, 0);
        aprovado(3, "PT-PAR", "POA", "FLN", executado,
                pouso("R1", 25000, executado, 3, 60));
        // P8 — em edição, válido, pronto para ser aprovado na demonstração
        long p8 = criar(4, "PR-PAS", "POA", "CWB", em(12, 0),
                sobrevoo("R1", 30000, em(12, 0)),
                pouso("R4", 30000, em(12, 28), 2, 60));
        LOG.info("Plano {} criado EM_EDICAO", p8);
        // P9 — abandonado
        long p9 = criar(1, "PT-PAR", "POA", "FLN", em(20, 0));
        servico.abandonar(p9);
        LOG.info("Plano {} ABANDONADO", p9);
        // P10 — aprovado e depois cancelado (reservas liberadas)
        long p10 = aprovado(4, "PR-CRG", "GRU", "POA", em(3, 0),
                pouso("R3", 26000, em(3, 0), 5, 30));
        if (em(3, 0).isAfter(LocalDateTime.now(relogio))) {
            servico.cancelar(p10);
            LOG.info("Plano {} CANCELADO", p10);
        } else {
            LOG.warn("Plano {} não foi cancelado: a partida já ocorreu", p10);
        }
    }

    private long aprovado(long piloto, String aeronave, String origem, String destino, LocalDateTime partida,
                          DadosTrecho... trechos) {
        long id = criar(piloto, aeronave, origem, destino, partida, trechos);
        servico.aprovar(id, AprovacaoEfetivada.eventIdCargaInicial(id));
        LOG.info("Plano {} APROVADO ({} {} → {} às {})", id, aeronave, origem, destino, partida);
        return id;
    }

    private long criar(long piloto, String aeronave, String origem, String destino, LocalDateTime partida,
                       DadosTrecho... trechos) {
        long id = servico.criar(new NovoPlano(piloto, aeronave, origem, destino, partida)).plano().id();
        if (trechos.length > 0) {
            servico.definirPercurso(id, List.of(trechos));
        }
        return id;
    }

    private static LocalDateTime em(int hora, int minuto) {
        return REFERENCIA.atTime(hora, minuto);
    }

    private static DadosTrecho sobrevoo(String aerovia, int altitude, LocalDateTime entrada) {
        return new DadosTrecho(aerovia, altitude, entrada, false, null, null);
    }

    private static DadosTrecho pouso(String aerovia, int altitude, LocalDateTime entrada, int vaga, int minutos) {
        return new DadosTrecho(aerovia, altitude, entrada, true, vaga, minutos);
    }
}
