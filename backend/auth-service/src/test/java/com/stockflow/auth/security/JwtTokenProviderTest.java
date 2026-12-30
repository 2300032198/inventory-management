package com.stockflow.auth.security;

import com.stockflow.auth.config.AuthProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtTokenProviderTest {

    private static final String TEST_SECRET =
            "dGVzdC1vbmx5LWp3dC1zaWduaW5nLWtleS1mb3Itc3RvY2tmbG93LW0xLXVuaXQtaW50ZWdyYXRpb24tdGVzdHM=";

    private JwtTokenProvider createProvider(long ttlSeconds, String issuer) {
        AuthProperties props = new AuthProperties(
                new AuthProperties.Jwt(TEST_SECRET, issuer, ttlSeconds, 3600),
                new AuthProperties.Cookie("refresh_token", "/api/v1/auth", false, "Lax"),
                4,
                new AuthProperties.RateLimit(5, 60),
                new AuthProperties.BootstrapAdmin(false, "", "", "", "")
        );
        return new JwtTokenProvider(props);
    }

    @Test
    void generatesAndValidatesAccessTokenWithExpectedClaims() {
        JwtTokenProvider provider = createProvider(900, "stockflow-auth");
        String token = provider.generateAccessToken(
                "user-123",
                "admin@stockflow.local",
                List.of("ROLE_ADMIN"),
                List.of("DASHBOARD_READ", "USERS_READ")
        );

        Claims claims = provider.parseAndValidate(token);
        StockFlowPrincipal principal = provider.toPrincipal(claims);

        assertThat(principal.userId()).isEqualTo("user-123");
        assertThat(principal.email()).isEqualTo("admin@stockflow.local");
        assertThat(principal.roles()).containsExactly("ROLE_ADMIN");
        assertThat(principal.permissions()).containsExactly("DASHBOARD_READ", "USERS_READ");
        assertThat(claims.getIssuer()).isEqualTo("stockflow-auth");
        assertThat(claims.getId()).isNotBlank();
    }

    @Test
    void rejectsExpiredToken() {
        JwtTokenProvider provider = createProvider(900, "stockflow-auth");
        String expired = Jwts.builder()
                .subject("user-123")
                .issuer("stockflow-auth")
                .issuedAt(Date.from(Instant.now().minusSeconds(120)))
                .expiration(Date.from(Instant.now().minusSeconds(60)))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(TEST_SECRET)), Jwts.SIG.HS256)
                .compact();

        assertThatThrownBy(() -> provider.parseAndValidate(expired))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsWrongIssuer() {
        JwtTokenProvider issuerA = createProvider(900, "issuer-a");
        JwtTokenProvider issuerB = createProvider(900, "issuer-b");

        String token = issuerA.generateAccessToken("u1", "a@b.com", List.of("ROLE_VIEWER"), List.of());

        assertThatThrownBy(() -> issuerB.parseAndValidate(token))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsTooShortSecret() {
        AuthProperties badProps = new AuthProperties(
                new AuthProperties.Jwt("c2hvcnQ=", "stockflow-auth", 900, 3600),
                new AuthProperties.Cookie("refresh_token", "/api/v1/auth", false, "Lax"),
                4,
                new AuthProperties.RateLimit(5, 60),
                new AuthProperties.BootstrapAdmin(false, "", "", "", "")
        );
        assertThatThrownBy(() -> new JwtTokenProvider(badProps))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32 bytes");
    }
}
