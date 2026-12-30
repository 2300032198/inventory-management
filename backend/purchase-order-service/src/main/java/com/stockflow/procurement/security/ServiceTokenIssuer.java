package com.stockflow.procurement.security;

import com.stockflow.procurement.config.ProcurementProperties;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

/**
 * Mints short-lived, least-privilege internal service JWTs for background
 * jobs (e.g., InventoryReceiptRetryScheduler) so they never call downstream
 * services with a null/missing Authorization header.
 */
@Component
public class ServiceTokenIssuer {

    private static final long TTL_SECONDS = 60;
    private final SecretKey signingKey;
    private final String issuer;

    public ServiceTokenIssuer(ProcurementProperties properties) {
        String secret = properties.jwt().secret();
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("JWT_SECRET must be configured for ServiceTokenIssuer");
        }
        this.signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        this.issuer = properties.jwt().issuer();
    }

    public String issueInventoryReceiptToken() {
        Instant now = Instant.now();
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .issuer(issuer)
                .subject("svc-purchase-order-service")
                .claim("email", "svc-purchase-order@internal.stockflow")
                .claim("roles", List.of("SERVICE"))
                .claim("perms", List.of("INVENTORY_RECEIPT_CREATE", "INVENTORY_BALANCE_VIEW"))
                .claim("type", "ACCESS")
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(TTL_SECONDS)))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }
}
