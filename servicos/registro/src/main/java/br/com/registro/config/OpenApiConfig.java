package br.com.registro.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI apiRegistro() {
        return new OpenAPI().info(new Info()
                .title("API de Registro de Aprovações")
                .version("1.0.0")
                .description("""
                        Histórico das aprovações efetivadas, consumidas da fila `aprovacoes`.
                        A consulta não depende da gestão nem do cadastro."""));
    }
}
