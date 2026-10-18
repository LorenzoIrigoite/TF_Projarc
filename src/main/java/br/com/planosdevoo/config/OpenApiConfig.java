package br.com.planosdevoo.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI apiPlanosDeVoo(@Value("${app.data-referencia}") String dataReferencia) {
        return new OpenAPI().info(new Info()
                .title("API de Planos de Voo")
                .version("1.0.0")
                .description("""
                        Backend para criação, validação e gerenciamento de planos de voo, com controle de \
                        ocupação de altitudes em aerovias e de vagas em aeroportos (slots de uma hora).

                        **Data de referência dos dados iniciais: %s** — use-a para testar validação, \
                        disponibilidade, reserva e conflitos. Horários são locais (America/Sao_Paulo), \
                        formato ISO-8601 sem fuso (ex.: 2026-12-01T08:00:00).

                        Erros seguem RFC 7807 (application/problem+json) com a propriedade `codigo`: \
                        400 dados inválidos, 404 inexistente, 409 conflito de estado ou de reserva, \
                        422 plano reprovado (com a lista `violacoes`).""".formatted(dataReferencia)));
    }
}
