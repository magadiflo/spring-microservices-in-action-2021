package dev.magadiflo.gateway.app.filters;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import reactor.core.publisher.Mono;

@Slf4j
@RequiredArgsConstructor
@Configuration
public class ResponseFilter {

    private final FilterUtils filterUtils;

    @Bean
    public GlobalFilter postGlobalFilter() {
        return (exchange, chain) -> chain.filter(exchange)
                .then(Mono.fromRunnable(() -> {
                    HttpHeaders headers = exchange.getRequest().getHeaders();
                    String correlationId = this.filterUtils.getCorrelationId(headers);

                    log.debug("Agregando el correlation ID a los headers salientes");

                    exchange.getResponse()
                            .getHeaders()
                            .add(FilterUtils.CORRELATION_ID, correlationId);

                    log.debug("Completando solicitud saliente para: {}", exchange.getRequest().getURI());
                }));
    }
}
