package br.com.registro.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class ClockConfig {

    @Bean
    Clock relogio() {
        return Clock.systemDefaultZone();
    }
}
