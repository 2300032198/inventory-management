package com.stockflow.notification;

import com.stockflow.notification.service.NotificationService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NotificationIntegrationTest {

    private static final String SECRET = "dGVzdC1zZWNyZXQta2V5LWZvci1zdG9ja2Zsb3ctbTUtdGVzdGluZy1vbmx5LTEyMzQ1Ng==";

    @Autowired MockMvc mockMvc;
    @Autowired NotificationService notificationService;

    private String mintToken(String userId) {
        SecretKey key = Keys.hmacShaKeyFor(io.jsonwebtoken.io.Decoders.BASE64.decode(SECRET));
        Instant now = Instant.now();
        return "Bearer " + Jwts.builder()
                .issuer("stockflow-auth")
                .subject(userId)
                .claim("email", userId + "@stockflow.local")
                .claim("roles", List.of("BUYER"))
                .claim("perms", List.of("NOTIFICATION_VIEW", "NOTIFICATION_MARK_READ", "NOTIFICATION_MANAGE_PREFERENCES"))
                .claim("type", "ACCESS")
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(3600)))
                .signWith(key)
                .compact();
    }

    @Test
    void idempotentIngestionAndStrictRecipientOwnership() throws Exception {
        String eventJson = """
                {
                  "eventId": "evt-po-approved-1",
                  "eventType": "PurchaseOrderApproved",
                  "eventVersion": 1,
                  "aggregateId": "po-123",
                  "actorId": "mgr-1",
                  "correlationId": "corr-1",
                  "payload": {
                    "poNumber": "PO-2026-000001",
                    "createdBy": "user-a"
                  }
                }
                """;

        assertThat(notificationService.processEvent("stockflow.procurement.events.v1", eventJson)).isTrue();
        // Duplicate delivery must be ignored by consumer inbox
        assertThat(notificationService.processEvent("stockflow.procurement.events.v1", eventJson)).isFalse();

        // Owner sees 1 unread notification
        mockMvc.perform(get("/api/v1/notifications/unread-count").header("Authorization", mintToken("user-a")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(1));

        // Another user sees 0 notifications
        mockMvc.perform(get("/api/v1/notifications/unread-count").header("Authorization", mintToken("user-b")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(0));

        // Preferences update works per user
        mockMvc.perform(put("/api/v1/notifications/preferences")
                        .header("Authorization", mintToken("user-a"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"eventType\":\"PurchaseOrderApproved\",\"inAppEnabled\":false,\"emailEnabled\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inAppEnabled").value(false))
                .andExpect(jsonPath("$.emailEnabled").value(true));

        // Mark all read clears unread count
        mockMvc.perform(post("/api/v1/notifications/read-all").header("Authorization", mintToken("user-a")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.updated").value(1));

        mockMvc.perform(get("/api/v1/notifications/unread-count").header("Authorization", mintToken("user-a")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(0));
    }

    @Test
    void requiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/notifications"))
                .andExpect(status().isUnauthorized());
    }
}
