package com.stockflow.gateway.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockflow.gateway.config.GatewayProperties;
import com.stockflow.gateway.security.GatewayJwtValidator;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class JwtAuthGlobalFilterTest {

    private static final String TEST_SECRET =
            "dGVzdC1vbmx5LWp3dC1zaWduaW5nLWtleS1mb3Itc3RvY2tmbG93LW0xLXVuaXQtaW50ZWdyYXRpb24tdGVzdHM=";

    private JwtAuthGlobalFilter filter;
    private SecretKey signingKey;

    @BeforeEach
    void setUp() {
        GatewayProperties props = new GatewayProperties(
                new GatewayProperties.Jwt(TEST_SECRET, "stockflow-auth"),
                List.of("/api/v1/auth/login", "/api/v1/auth/refresh", "/api/v1/auth/logout", "/actuator/health")
        );
        filter = new JwtAuthGlobalFilter(new GatewayJwtValidator(props), props, new ObjectMapper());
        signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(TEST_SECRET));
    }

    @Test
    void allowsPublicRouteAndStripsSpoofedHeaders() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/v1/auth/login")
                        .header("X-User-Id", "spoofed-admin")
                        .header("X-User-Roles", "ROLE_ADMIN")
        );

        AtomicReference<ServerWebExchange> captured = new AtomicReference<>();
        GatewayFilterChain chain = ex -> {
            captured.set(ex);
            return Mono.empty();
        };

        StepVerifier.create(filter.filter(exchange, chain)).verifyComplete();

        assertThat(captured.get()).isNotNull();
        assertThat(captured.get().getRequest().getHeaders().get("X-User-Id")).isNull();
        assertThat(captured.get().getRequest().getHeaders().get("X-User-Roles")).isNull();
    }

    @Test
    void rejectsProtectedRouteWithoutToken() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/auth/me")
        );

        StepVerifier.create(filter.filter(exchange, ex -> Mono.empty())).verifyComplete();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(exchange.getResponse().getBodyAsString().block()).contains("AUTH_MISSING_TOKEN");
    }

    @Test
    void acceptsValidJwtAndPropagatesTrustedClaimsHeaders() {
        String jwt = Jwts.builder()
                .subject("user-42")
                .issuer("stockflow-auth")
                .claim("email", "admin@stockflow.local")
                .claim("roles", List.of("ROLE_ADMIN"))
                .claim("perms", List.of("USERS_READ"))
                .issuedAt(Date.from(Instant.now()))
                .expiration(Date.from(Instant.now().plusSeconds(300)))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();

        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt)
                        .header("X-User-Id", "spoofed-id")
        );

        AtomicReference<ServerWebExchange> captured = new AtomicReference<>();
        StepVerifier.create(filter.filter(exchange, ex -> {
            captured.set(ex);
            return Mono.empty();
        })).verifyComplete();

        assertThat(captured.get()).isNotNull();
        assertThat(captured.get().getRequest().getHeaders().getFirst("X-User-Id")).isEqualTo("user-42");
        assertThat(captured.get().getRequest().getHeaders().getFirst("X-User-Email")).isEqualTo("admin@stockflow.local");
        assertThat(captured.get().getRequest().getHeaders().getFirst("X-User-Roles")).isEqualTo("ROLE_ADMIN");
    }

    @Test
    void rejectsExpiredOrInvalidJwt() {
        String expired = Jwts.builder()
                .subject("user-42")
                .issuer("stockflow-auth")
                .issuedAt(Date.from(Instant.now().minusSeconds(120)))
                .expiration(Date.from(Instant.now().minusSeconds(60)))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();

        MockServerWebExchange expiredExchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + expired)
        );
        StepVerifier.create(filter.filter(expiredExchange, ex -> Mono.empty())).verifyComplete();
        assertThat(expiredExchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        MockServerWebExchange invalidExchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer not.a.jwt")
        );
        StepVerifier.create(filter.filter(invalidExchange, ex -> Mono.empty())).verifyComplete();
        assertThat(invalidExchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
