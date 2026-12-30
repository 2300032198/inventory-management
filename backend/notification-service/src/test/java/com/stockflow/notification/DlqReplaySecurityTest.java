package com.stockflow.notification;

import com.stockflow.notification.entity.NotificationDlqEvent;
import com.stockflow.notification.service.DlqService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DlqReplaySecurityTest {

    private static final String SECRET = "dGVzdC1zZWNyZXQta2V5LWZvci1zdG9ja2Zsb3ctbTUtdGVzdGluZy1vbmx5LTEyMzQ1Ng==";

    @Autowired MockMvc mockMvc;
    @Autowired DlqService dlqService;

    private String mintToken(String userId, List<String> roles) {
        SecretKey key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(SECRET));
        Instant now = Instant.now();
        return "Bearer " + Jwts.builder()
                .issuer("stockflow-auth")
                .subject(userId)
                .claim("email", userId + "@stockflow.local")
                .claim("roles", roles)
                .claim("perms", List.of("NOTIFICATION_VIEW"))
                .claim("type", "ACCESS")
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(3600)))
                .signWith(key)
                .compact();
    }

    @Test
    void nonAdminCannotListOrReplayDlqAndAdminCanReplaySafely() throws Exception {
        String validEvent = """
                {
                  "eventId": "evt-dlq-replay-1",
                  "eventType": "PurchaseOrderApproved",
                  "eventVersion": 1,
                  "aggregateId": "po-999",
                  "actorId": "mgr-1",
                  "payload": { "poNumber": "PO-2026-000999", "createdBy": "buyer-dlq" }
                }
                """;
        NotificationDlqEvent dlq = dlqService.recordFailure(
                "evt-dlq-replay-1", "stockflow.procurement.events.v1",
                "PurchaseOrderApproved", validEvent, "Transient DB outage"
        );

        // Non-admin must be forbidden
        mockMvc.perform(get("/api/v1/notifications/dlq")
                        .header("Authorization", mintToken("viewer-1", List.of("VIEWER"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/notifications/dlq/" + dlq.getId() + "/replay")
                        .header("Authorization", mintToken("viewer-1", List.of("VIEWER"))))
                .andExpect(status().isForbidden());

        // Admin replays once -> SUCCEEDED
        mockMvc.perform(post("/api/v1/notifications/dlq/" + dlq.getId() + "/replay")
                        .header("Authorization", mintToken("admin-1", List.of("ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.outcome").value("SUCCEEDED"));

        // Second replay -> SKIPPED_DUPLICATE (never creates duplicate business notification)
        mockMvc.perform(post("/api/v1/notifications/dlq/" + dlq.getId() + "/replay")
                        .header("Authorization", mintToken("admin-1", List.of("ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.outcome").value("SKIPPED_DUPLICATE"));

        // Audit history recorded both replay attempts
        mockMvc.perform(get("/api/v1/notifications/dlq/" + dlq.getId() + "/history")
                        .header("Authorization", mintToken("admin-1", List.of("ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }
}
