package br.com.gateway;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.ConnectException;

/**
 * Instância ainda listada no Eureka mas que não aceita conexão (caiu sem se desregistrar) vira
 * 503, igual ao caso "nenhuma instância registrada". Sem isto o Gateway responde 500.
 */
@Component
class DestinoIndisponivelFilter implements GlobalFilter, Ordered {

    private static final Logger LOG = LoggerFactory.getLogger(DestinoIndisponivelFilter.class);

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        return chain.filter(exchange).onErrorMap(ConnectException.class, e -> {
            LOG.warn("Destino indisponível para {}: {}", exchange.getRequest().getPath(), e.getMessage());
            return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Serviço de destino indisponível", e);
        });
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
