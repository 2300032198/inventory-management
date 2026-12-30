package com.stockflow.supplier.security;

import com.stockflow.supplier.config.SupplierProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.List;

@Component
public class JwtTokenValidator {

    private final SecretKey signingKey;
    private final String issuer;

    public JwtTokenValidator(SupplierProperties properties) {
        String secret = properties.jwt().secret();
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
        this.issuer = properties.jwt().issuer();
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
