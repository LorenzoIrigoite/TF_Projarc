package br.com.planosdevoo.config;

import br.com.planosdevoo.domain.validacao.ValidadorPlano;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** Disponibiliza objetos do domínio (que não conhece Spring) como beans. */
@Configuration
public class DominioConfig {

    public static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    /**
     * Relógio do sistema. Com {@code app.relogio.instante-fixo} definido, o "agora" fica fixo
     * (útil em testes e demonstrações); caso contrário, usa o relógio real no fuso do sistema.
     */
    @Bean
    public Clock relogio(@Value("${app.relogio.instante-fixo:}") String instanteFixo) {
        if (instanteFixo == null || instanteFixo.isBlank()) {
            return Clock.system(FUSO);
        }
        return Clock.fixed(LocalDateTime.parse(instanteFixo).atZone(FUSO).toInstant(), FUSO);
    }

    @Bean
    public ValidadorPlano validadorPlano() {
        return ValidadorPlano.padrao();
    }
}
