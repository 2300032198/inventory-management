package com.stockflow.gateway.exception;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockflow.gateway.filter.CorrelationIdGlobalFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
@Order(-2)
public class GlobalGatewayErrorHandler implements ErrorWebExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalGatewayErrorHandler.class);

    private final ObjectMapper objectMapper;

    public GlobalGatewayErrorHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        ServerHttpResponse response = exchange.getResponse();
        if (response.isCommitted()) {
            return Mono.error(ex);
        }

        HttpStatus status = resolveStatus(ex);
        String code = switch (status) {
            case NOT_FOUND -> "GATEWAY_ROUTE_NOT_FOUND";
            case SERVICE_UNAVAILABLE -> "GATEWAY_SERVICE_UNAVAILABLE";
            case GATEWAY_TIMEOUT -> "GATEWAY_TIMEOUT";
            case TOO_MANY_REQUESTS -> "GATEWAY_RATE_LIMITED";
            default -> "GATEWAY_ERROR";
        };
        String message = switch (status) {
            case NOT_FOUND -> "The requested API endpoint does not exist.";
            case SERVICE_UNAVAILABLE -> "The downstream service is currently unavailable.";
            case GATEWAY_TIMEOUT -> "The downstream service timed out.";
            case TOO_MANY_REQUESTS -> "Too many requests. Please slow down and try again.";
            default -> "An unexpected gateway error occurred.";
        };

        String correlationId = response.getHeaders().getFirst(CorrelationIdGlobalFilter.HEADER_NAME);
        if (status.is5xxServerError()) {
            log.error("Gateway error status={} path={} correlationId={} type={}",
                    status.value(), exchange.getRequest().getURI().getPath(), correlationId, ex.getClass().getSimpleName());
        }

        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("code", code);
        body.put("message", message);
        body.put("path", exchange.getRequest().getURI().getPath());
        body.put("correlationId", correlationId);

        byte[] bytes;
        try {
            bytes = objectMapper.writeValueAsBytes(body);
        } catch (JsonProcessingException jsonEx) {
            bytes = ("{\"status\":" + status.value() + ",\"code\":\"" + code + "\"}")
                    .getBytes(StandardCharsets.UTF_8);
        }
        DataBuffer buffer = response.bufferFactory().wrap(bytes);
        return response.writeWith(Mono.just(buffer));
    }

    private HttpStatus resolveStatus(Throwable ex) {
        if (ex instanceof ResponseStatusException rse) {
            HttpStatusCode code = rse.getStatusCode();
            HttpStatus resolved = HttpStatus.resolve(code.value());
            if (resolved != null) {
                return resolved;
            }
        }
        return HttpStatus.BAD_GATEWAY;
    }
}
