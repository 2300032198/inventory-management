package com.stockflow.gateway.filter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockflow.gateway.config.GatewayProperties;
import com.stockflow.gateway.security.GatewayJwtValidator;
import io.jsonwebtoken.Claims;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class JwtAuthGlobalFilter implements GlobalFilter, Ordered {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();

    private final GatewayJwtValidator jwtValidator;
    private final GatewayProperties properties;
    private final ObjectMapper objectMapper;

    public JwtAuthGlobalFilter(
            GatewayJwtValidator jwtValidator,
            GatewayProperties properties,
            ObjectMapper objectMapper
    ) {
        this.jwtValidator = jwtValidator;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    @SuppressWarnings("unchecked")
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        // Always strip client-supplied identity headers to prevent spoofing
        ServerHttpRequest.Builder sanitized = request.mutate()
                .headers(h -> {
                    h.remove("X-User-Id");
                    h.remove("X-User-Email");
                    h.remove("X-User-Roles");
                    h.remove("X-User-Permissions");
                });

        if (request.getMethod() == HttpMethod.OPTIONS || isPublicPath(path)) {
            return chain.filter(exchange.mutate().request(sanitized.build()).build());
        }

        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            return writeUnauthorized(exchange, "AUTH_MISSING_TOKEN",
                    "Access token is required to access this resource.");
        }

        String token = authHeader.substring(BEARER_PREFIX.length()).trim();
        if (token.isEmpty()) {
            return writeUnauthorized(exchange, "AUTH_INVALID_TOKEN",
                    "Access token is missing, invalid, or expired.");
        }

        Claims claims;
        try {
            claims = jwtValidator.validate(token);
        } catch (IllegalArgumentException ex) {
            return writeUnauthorized(exchange, "AUTH_INVALID_TOKEN",
                    "Access token is missing, invalid, or expired.");
        }

        List<String> roles = claims.get("roles", List.class);
        List<String> perms = claims.get("perms", List.class);

        ServerHttpRequest authenticated = sanitized
                .header("X-User-Id", claims.getSubject() == null ? "" : claims.getSubject())
                .header("X-User-Email", claims.get("email", String.class) == null ? "" : claims.get("email", String.class))
                .header("X-User-Roles", roles == null ? "" : String.join(",", roles))
                .header("X-User-Permissions", perms == null ? "" : String.join(",", perms))
                .build();

        return chain.filter(exchange.mutate().request(authenticated).build());
    }

    private boolean isPublicPath(String path) {
        List<String> publicPaths = properties.publicPaths();
        if (publicPaths == null) {
            return false;
        }
        return publicPaths.stream().anyMatch(pattern -> PATH_MATCHER.match(pattern, path));
    }

    private Mono<Void> writeUnauthorized(ServerWebExchange exchange, String code, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", HttpStatus.UNAUTHORIZED.value());
        body.put("error", HttpStatus.UNAUTHORIZED.getReasonPhrase());
        body.put("code", code);
        body.put("message", message);
        body.put("path", exchange.getRequest().getURI().getPath());
        body.put("correlationId", exchange.getResponse().getHeaders().getFirst(CorrelationIdGlobalFilter.HEADER_NAME));

        byte[] bytes;
        try {
            bytes = objectMapper.writeValueAsBytes(body);
        } catch (JsonProcessingException ex) {
            bytes = ("{\"status\":401,\"code\":\"" + code + "\"}").getBytes(StandardCharsets.UTF_8);
        }
        DataBuffer buffer = response.bufferFactory().wrap(bytes);
        return response.writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }
}
