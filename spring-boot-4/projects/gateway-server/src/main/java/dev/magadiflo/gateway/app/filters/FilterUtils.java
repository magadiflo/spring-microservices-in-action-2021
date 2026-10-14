package dev.magadiflo.gateway.app.filters;

import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

@Component
public class FilterUtils {

    public static final String CORRELATION_ID = "tmx-correlation-id";
    public static final String AUTH_TOKEN = "Authorization";
    public static final String USER_ID = "tmx-user-id";
    public static final String ORG_ID = "tmx-org-id";
    public static final String PRE_FILTER_TYPE = "pre";
    public static final String POST_FILTER_TYPE = "post";
    public static final String ROUTE_FILTER_TYPE = "route";

    public String getCorrelationId(HttpHeaders httpHeaders) {
        String correlationId = httpHeaders.getFirst(CORRELATION_ID);
        return correlationId != null && !correlationId.isBlank()
                ? correlationId
                : null;
    }

    public ServerWebExchange addRequestHeader(ServerWebExchange exchange, String headerName, String headerValue) {
        ServerHttpRequest updatedRequest = exchange.getRequest()
                .mutate()
                .header(headerName, headerValue)
                .build();
        return exchange.mutate()
                .request(updatedRequest)
                .build();
    }

    public ServerWebExchange addCorrelationId(ServerWebExchange exchange, String correlationId) {
        return this.addRequestHeader(exchange, CORRELATION_ID, correlationId);
    }

    public String getAuthToken(HttpHeaders httpHeaders) {
        String authToken = httpHeaders.getFirst(AUTH_TOKEN);
        return authToken != null && !authToken.isBlank()
                ? authToken
                : null;
    }
}
