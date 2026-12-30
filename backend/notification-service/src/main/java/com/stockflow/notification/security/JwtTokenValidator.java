package com.stockflow.notification.security;

import com.stockflow.notification.config.NotificationProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.List;

@Component
public class JwtTokenValidator {

    private final NotificationProperties properties;

    public JwtTokenValidator(NotificationProperties properties) {
        this.properties = properties;
    }

    public StockFlowPrincipal validate(String token) {
        String secret = properties.jwt() != null ? properties.jwt().secret() : "";
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("JWT secret is not properly configured");
        }
        byte[] keyBytes = Decoders.BASE64.decode(secret);
        if (keyBytes.length < 32) {
            throw new IllegalStateException("JWT secret must decode to at least 32 bytes (256 bits)");
        }
        SecretKey key = Keys.hmacShaKeyFor(keyBytes);
        Claims claims = Jwts.parser()
                .verifyWith(key)
                .requireIssuer(properties.jwt().issuer())
                .build()
                .parseSignedClaims(token)
                .getPayload();

        String type = claims.get("type", String.class);
        if (type != null && !"ACCESS".equals(type)) {
            throw new IllegalArgumentException("Invalid token type");
        }

        @SuppressWarnings("unchecked")
        List<String> roles = claims.get("roles", List.class);
        @SuppressWarnings("unchecked")
        List<String> permissions = claims.get("perms", List.class);
        return new StockFlowPrincipal(
                claims.getSubject(),
                claims.get("email", String.class),
                roles == null ? List.of() : roles,
                permissions == null ? List.of() : permissions
        );
    }
}
