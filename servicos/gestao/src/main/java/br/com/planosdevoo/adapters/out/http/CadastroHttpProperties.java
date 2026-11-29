package br.com.planosdevoo.adapters.out.http;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "app.cadastro.http")
public record CadastroHttpProperties(
        boolean enabled,
        String baseUrl,
        Duration connectTimeout,
        Duration readTimeout) {
}
