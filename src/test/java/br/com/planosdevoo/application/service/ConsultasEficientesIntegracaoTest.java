package br.com.planosdevoo.application.service;

import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * O banco da demonstração é remoto (Supabase): cada ida e volta custa ~100 ms. Listar planos e
 * aprovar um plano com permanência longa não podem gerar uma consulta por plano ou por slot.
 */
@SpringBootTest(properties = {"spring.jpa.properties.hibernate.generate_statistics=true",
        "app.relogio.instante-fixo=2026-11-01T00:00:00"})
@ActiveProfiles("test")
class ConsultasEficientesIntegracaoTest {

    @Autowired PlanoDeVooService servico;
    @Autowired EntityManagerFactory emf;

    private Statistics estatisticas;

    @BeforeEach
    void preparar() {
        estatisticas = emf.unwrap(SessionFactory.class).getStatistics();
    }

    private long criarPlano(LocalDateTime partida, int vaga, int permanencia) {
        long id = servico.criar(new NovoPlano(1L, "PR-PAS", "POA", "CWB", partida)).plano().id();
        servico.definirPercurso(id, List.of(
                new DadosTrecho("R1", 30000, partida, false, null, null),
                new DadosTrecho("R4", 30000, partida.plusMinutes(28), true, vaga, permanencia)));
        return id;
    }

    @Test
    void listarPlanosNaoFazUmaConsultaPorPlano() {
        for (int i = 0; i < 6; i++) {
            criarPlano(LocalDateTime.of(2027, 5, 1 + i, 12, 0), 1, 60);
        }
        estatisticas.clear();

        assertThat(servico.listar(Optional.empty())).hasSizeGreaterThanOrEqualTo(6);

        assertThat(estatisticas.getPrepareStatementCount()).isLessThanOrEqualTo(5);
    }

    @Test
    void aprovarPlanoComPermanenciaLongaNaoFazUmaConsultaPorSlot() {
        long id = criarPlano(LocalDateTime.of(2027, 6, 1, 12, 0), 3, 600);
        estatisticas.clear();

        servico.aprovar(id);

        // 11 slots de vaga + 2 de aerovia: as consultas não podem crescer com o número de slots
        assertThat(estatisticas.getPrepareStatementCount()).isLessThanOrEqualTo(15);
    }
}
