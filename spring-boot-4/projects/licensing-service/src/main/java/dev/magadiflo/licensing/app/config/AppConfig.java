package dev.magadiflo.licensing.app.config;

import dev.magadiflo.licensing.app.utils.PropagationInterceptor;
import dev.magadiflo.licensing.app.utils.UserContextInterceptor;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestTemplate;

import java.util.List;

@Configuration
public class AppConfig {

    @LoadBalanced
    @Bean
    public RestTemplate restTemplate() {
        RestTemplate restTemplate = new RestTemplate();

        restTemplate.getInterceptors().addAll(
                List.of(new UserContextInterceptor(), new PropagationInterceptor())
        );

        return restTemplate;
    }

    @LoadBalanced
    @Bean(name = "orgRestClient")
    public RestClient.Builder loadBalancedRestClientBuilder() {
        return RestClient.builder()
                .requestInterceptor(new UserContextInterceptor())
                .requestInterceptor(new PropagationInterceptor());
    }

    @Primary
    @Bean
    public RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }
}
