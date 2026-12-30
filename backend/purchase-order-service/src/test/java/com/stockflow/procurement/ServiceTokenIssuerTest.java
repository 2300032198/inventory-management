package com.stockflow.procurement;

import com.stockflow.procurement.config.ProcurementProperties;
import com.stockflow.procurement.security.ServiceTokenIssuer;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ServiceTokenIssuerTest {

    private static final String SECRET = "dGVzdC1zZWNyZXQta2V5LWZvci1zdG9ja2Zsb3ctbTUtdGVzdGluZy1vbmx5LTEyMzQ1Ng==";

    @Test
    void issuesShortLivedLeastPrivilegeServiceToken() {
        var props = new ProcurementProperties(
                new ProcurementProperties.Jwt(SECRET, "stockflow-auth"),
                new ProcurementProperties.Kafka(false, "t", 1000),
                new ProcurementProperties.External(false, false, "", "", "", ""),
                new ProcurementProperties.Approval(true, BigDecimal.TEN, false),
                new ProcurementProperties.ReceiptRetry(false, 1000, 3)
        );
        var issuer = new ServiceTokenIssuer(props);
        String token = issuer.issueInventoryReceiptToken();
        Claims claims = Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(SECRET)))
                .requireIssuer("stockflow-auth")
                .build()
                .parseSignedClaims(token)
                .getPayload();

        assertThat(claims.getSubject()).isEqualTo("svc-purchase-order-service");
        assertThat(claims.get("roles", List.class)).containsExactly("SERVICE");
        assertThat(claims.get("perms", List.class)).containsExactly("INVENTORY_RECEIPT_CREATE", "INVENTORY_BALANCE_VIEW");
    }
}
