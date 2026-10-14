package dev.magadiflo.gateway.app.filters;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.binary.Base64;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

@Slf4j
@RequiredArgsConstructor
@Order(1)
@Component
public class TrackingFilter implements GlobalFilter {

    private final FilterUtils filterUtils;
    private final ObjectMapper objectMapper;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        HttpHeaders headers = exchange.getRequest().getHeaders();
        String correlationId = this.filterUtils.getCorrelationId(headers);

        if (correlationId != null) {
            log.debug("Se encontró {} en tracking filter: {}", FilterUtils.CORRELATION_ID, correlationId);
        } else {
            correlationId = this.generateCorrelationId();
            exchange = this.filterUtils.addCorrelationId(exchange, correlationId);
            log.debug("{} generado en el tracking filter: {}", FilterUtils.CORRELATION_ID, correlationId);
        }

        log.info("El nombre del usuario autenticado es: {}", this.getUsername(headers));
        return chain.filter(exchange);
    }

    private String generateCorrelationId() {
        return UUID.randomUUID().toString();
    }

    private String getUsername(HttpHeaders httpHeaders) {
        String username = "";

        if (this.filterUtils.getAuthToken(httpHeaders) != null) {
            String jwt = this.filterUtils.getAuthToken(httpHeaders).replace("Bearer ", "");
            String json = this.payload(jwt);
            JsonNode jsonNode = this.objectMapper.readTree(json);
            username = jsonNode.get("preferred_username").asString();
        }

        return username;
    }

    private String payload(String jwt) {
        String[] jwtParts = jwt.split("\\.");
        String base64EncodedPayload = jwtParts[1];
        Base64 base64 = Base64.builder()
                .setUrlSafe(true)
                .get();
        return new String(base64.decode(base64EncodedPayload));
    }
}
