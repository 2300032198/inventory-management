package com.stockflow.auth.security;

import com.stockflow.auth.config.AuthProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@Component
public class JwtTokenProvider {

    private final SecretKey signingKey;
    private final String issuer;
    private final long accessTokenTtlSeconds;

    public JwtTokenProvider(AuthProperties authProperties) {
        String secret = authProperties.jwt().secret();
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("JWT_SECRET must be configured and non-empty");
        }
        byte[] keyBytes;
        try {
            keyBytes = Decoders.BASE64.decode(secret);
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("JWT_SECRET must be a valid Base64-encoded key", ex);
        }
        if (keyBytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET must decode to at least 32 bytes (256 bits)");
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        this.issuer = authProperties.jwt().issuer();
        this.accessTokenTtlSeconds = authProperties.jwt().accessTokenTtlSeconds();
    }

    public String generateAccessToken(
            String userId,
            String email,
            List<String> roles,
            List<String> permissions
    ) {
        Instant now = Instant.now();
        Instant expiry = now.plusSeconds(accessTokenTtlSeconds);

        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .issuer(issuer)
                .subject(userId)
                .claim("email", email)
                .claim("roles", roles)
                .claim("perms", permissions)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    public Claims parseAndValidate(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(signingKey)
                    .requireIssuer(issuer)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (JwtException | IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid or expired JWT token", ex);
        }
    }

    public long getAccessTokenTtlSeconds() {
        return accessTokenTtlSeconds;
    }

    @SuppressWarnings("unchecked")
    public StockFlowPrincipal toPrincipal(Claims claims) {
        List<String> roles = claims.get("roles", List.class);
        List<String> perms = claims.get("perms", List.class);
        return new StockFlowPrincipal(
                claims.getSubject(),
                claims.get("email", String.class),
                roles == null ? List.of() : List.copyOf(roles),
                perms == null ? List.of() : List.copyOf(perms)
        );
    }
}
