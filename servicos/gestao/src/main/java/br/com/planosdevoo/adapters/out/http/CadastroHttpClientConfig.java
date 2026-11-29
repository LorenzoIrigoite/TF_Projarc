package br.com.planosdevoo.adapters.out.http;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(CadastroHttpProperties.class)
class CadastroHttpClientConfig {

    /**
     * RestClient com LoadBalancer Eureka. A URL lógica {@code http://cadastro-rede} equivale a
     * {@code lb://cadastro-rede}: o interceptor resolve instâncias no registro.
     */
    @Bean
    @LoadBalanced
    @ConditionalOnProperty(name = "app.cadastro.http.enabled", havingValue = "true", matchIfMissing = true)
    RestClient.Builder cadastroLoadBalancedRestClientBuilder(CadastroHttpProperties props) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(props.connectTimeout());
        factory.setReadTimeout(props.readTimeout());
        return RestClient.builder().requestFactory(factory);
    }

    @Bean
    @ConditionalOnProperty(name = "app.cadastro.http.enabled", havingValue = "true", matchIfMissing = true)
    RestClient cadastroRestClient(
            @Qualifier("cadastroLoadBalancedRestClientBuilder") RestClient.Builder cadastroLoadBalancedRestClientBuilder,
            CadastroHttpProperties props) {
        return cadastroLoadBalancedRestClientBuilder.baseUrl(props.baseUrl()).build();
    }
}
