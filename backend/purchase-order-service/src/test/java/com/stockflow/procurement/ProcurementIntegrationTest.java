package com.stockflow.procurement;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockflow.procurement.entity.OutboxStatus;
import com.stockflow.procurement.entity.ReceiptIntegrationStatus;
import com.stockflow.procurement.repository.PoOutboxEventRepository;
import com.stockflow.procurement.repository.PurchaseOrderReceiptRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProcurementIntegrationTest {

    private static final String SECRET = "dGVzdC1zZWNyZXQta2V5LWZvci1zdG9ja2Zsb3ctbTUtdGVzdGluZy1vbmx5LTEyMzQ1Ng==";

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired PoOutboxEventRepository outboxRepo;
    @Autowired PurchaseOrderReceiptRepository receiptRepo;

    private String mintToken(String userId, List<String> roles, List<String> perms) {
        SecretKey key = Keys.hmacShaKeyFor(io.jsonwebtoken.io.Decoders.BASE64.decode(SECRET));
        Instant now = Instant.now();
        return "Bearer " + Jwts.builder()
                .issuer("stockflow-auth")
                .subject(userId)
                .claim("email", userId + "@stockflow.local")
                .claim("roles", roles)
                .claim("perms", perms)
                .claim("type", "ACCESS")
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(3600)))
                .signWith(key)
                .compact();
    }

    private String buyerToken() {
        return mintToken("buyer-1", List.of("BUYER"), List.of(
                "PROCUREMENT_REQUISITION_VIEW", "PROCUREMENT_REQUISITION_CREATE", "PROCUREMENT_REQUISITION_SUBMIT",
                "PROCUREMENT_PO_VIEW", "PROCUREMENT_PO_CREATE", "PROCUREMENT_PO_UPDATE", "PROCUREMENT_PO_CANCEL",
                "PROCUREMENT_GRN_VIEW", "PROCUREMENT_GRN_CREATE", "PROCUREMENT_GRN_ACCEPT", "PROCUREMENT_GRN_REJECT"
        ));
    }

    private String approverToken(String userId) {
        return mintToken(userId, List.of("MANAGER"), List.of(
                "PROCUREMENT_PO_VIEW", "PROCUREMENT_PO_APPROVE", "PROCUREMENT_PO_REJECT", "PROCUREMENT_REPORT_VIEW"
        ));
    }

    @Test
    void unauthorizedAndForbiddenChecks() throws Exception {
        mockMvc.perform(get("/api/v1/procurement/purchase-orders"))
                .andExpect(status().isUnauthorized());

        String minimalPo = objectMapper.writeValueAsString(Map.of(
                "supplierId", "sup-1",
                "deliveryWarehouseId", "wh-1",
                "items", List.of(Map.of(
                        "productId", "prod-1",
                        "orderedQuantity", 1,
                        "unitPrice", 10
                ))
        ));
        mockMvc.perform(post("/api/v1/procurement/purchase-orders")
                        .header("Authorization", approverToken("mgr-1"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(minimalPo))
                .andExpect(status().isForbidden());
    }

    @Test
    void endToEndProcurementAndGrnLifecycle() throws Exception {
        long outboxBefore = outboxRepo.countByStatus(OutboxStatus.PENDING);

        // 1. Create and submit requisition
        String prBody = objectMapper.writeValueAsString(Map.of(
                "warehouseId", "wh-1",
                "currency", "USD",
                "notes", "Restock bolts",
                "items", List.of(Map.of(
                        "productId", "prod-1",
                        "supplierId", "sup-1",
                        "unitOfMeasure", "EACH",
                        "requestedQuantity", 10,
                        "estimatedUnitPrice", 12.50
                ))
        ));
        MvcResult prRes = mockMvc.perform(post("/api/v1/procurement/requisitions")
                        .header("Authorization", buyerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(prBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.estimatedTotal").value(125.0))
                .andReturn();
        String prId = objectMapper.readTree(prRes.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(post("/api/v1/procurement/requisitions/" + prId + "/submit")
                        .header("Authorization", buyerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBMITTED"));

        // 2. Create PO with Idempotency-Key and server-authoritative BigDecimal totals
        String poBody = objectMapper.writeValueAsString(Map.of(
                "requisitionId", prId,
                "supplierId", "sup-1",
                "deliveryWarehouseId", "wh-1",
                "currency", "USD",
                "paymentTerms", "NET30",
                "items", List.of(Map.of(
                        "productId", "prod-1",
                        "unitOfMeasure", "EACH",
                        "orderedQuantity", 10,
                        "unitPrice", 12.50,
                        "taxRate", 0.10,
                        "lineDiscount", 5.00
                ))
        ));
        MvcResult poRes = mockMvc.perform(post("/api/v1/procurement/purchase-orders")
                        .header("Authorization", buyerToken())
                        .header("Idempotency-Key", "idem-po-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(poBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.subtotalAmount").value(125.0))
                .andExpect(jsonPath("$.discountAmount").value(5.0))
                .andExpect(jsonPath("$.taxAmount").value(12.0))
                .andExpect(jsonPath("$.totalAmount").value(132.0))
                .andReturn();
        JsonNode poJson = objectMapper.readTree(poRes.getResponse().getContentAsString());
        String poId = poJson.get("id").asText();
        String poItemId = poJson.get("items").get(0).get("id").asText();

        // Replay with same Idempotency-Key returns same PO
        mockMvc.perform(post("/api/v1/procurement/purchase-orders")
                        .header("Authorization", buyerToken())
                        .header("Idempotency-Key", "idem-po-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(poBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(poId));

        // 3. Submit PO for approval
        mockMvc.perform(post("/api/v1/procurement/purchase-orders/" + poId + "/submit")
                        .header("Authorization", buyerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_APPROVAL"));

        // 4. Self-approval must be blocked
        String selfApprover = mintToken("buyer-1", List.of("ADMIN"), List.of("PROCUREMENT_PO_APPROVE"));
        mockMvc.perform(post("/api/v1/procurement/purchase-orders/" + poId + "/approve")
                        .header("Authorization", selfApprover)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("SELF_APPROVAL_FORBIDDEN"));

        // 5. Independent approver approves PO
        mockMvc.perform(post("/api/v1/procurement/purchase-orders/" + poId + "/approve")
                        .header("Authorization", approverToken("mgr-1"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comments\":\"Approved within budget\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        // 6. GRN invariant violation (accepted + rejected + damaged != received)
        String badGrn = objectMapper.writeValueAsString(Map.of(
                "purchaseOrderId", poId,
                "items", List.of(Map.of(
                        "purchaseOrderItemId", poItemId,
                        "destinationBinId", "bin-1",
                        "receivedQuantity", 5,
                        "acceptedQuantity", 4,
                        "rejectedQuantity", 0,
                        "damagedQuantity", 0
                ))
        ));
        mockMvc.perform(post("/api/v1/procurement/grns")
                        .header("Authorization", buyerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badGrn))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("GRN_QUANTITY_MISMATCH"));

        // 7. Partial GRN (receive 4, accept 4) -> PO becomes PARTIALLY_RECEIVED
        String grn1Body = objectMapper.writeValueAsString(Map.of(
                "purchaseOrderId", poId,
                "notes", "First delivery",
                "items", List.of(Map.of(
                        "purchaseOrderItemId", poItemId,
                        "destinationBinId", "bin-1",
                        "receivedQuantity", 4,
                        "acceptedQuantity", 4,
                        "rejectedQuantity", 0,
                        "damagedQuantity", 0
                ))
        ));
        MvcResult grn1Res = mockMvc.perform(post("/api/v1/procurement/grns")
                        .header("Authorization", buyerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(grn1Body))
                .andExpect(status().isCreated())
                .andReturn();
        String grn1Id = objectMapper.readTree(grn1Res.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(post("/api/v1/procurement/grns/" + grn1Id + "/accept")
                        .header("Authorization", buyerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.receipts[0].integrationStatus").value("PENDING"));

        mockMvc.perform(get("/api/v1/procurement/purchase-orders/" + poId)
                        .header("Authorization", buyerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PARTIALLY_RECEIVED"));

        // 8. Over-receipt rejected (trying to accept 7 when only 6 remain)
        String overGrn = objectMapper.writeValueAsString(Map.of(
                "purchaseOrderId", poId,
                "items", List.of(Map.of(
                        "purchaseOrderItemId", poItemId,
                        "destinationBinId", "bin-1",
                        "receivedQuantity", 7,
                        "acceptedQuantity", 7,
                        "rejectedQuantity", 0,
                        "damagedQuantity", 0
                ))
        ));
        mockMvc.perform(post("/api/v1/procurement/grns")
                        .header("Authorization", buyerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(overGrn))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("OVER_RECEIPT_NOT_ALLOWED"));

        // 9. Final GRN (accept remaining 6) -> PO becomes FULLY_RECEIVED
        String grn2Body = objectMapper.writeValueAsString(Map.of(
                "purchaseOrderId", poId,
                "items", List.of(Map.of(
                        "purchaseOrderItemId", poItemId,
                        "destinationBinId", "bin-1",
                        "receivedQuantity", 6,
                        "acceptedQuantity", 6,
                        "rejectedQuantity", 0,
                        "damagedQuantity", 0
                ))
        ));
        MvcResult grn2Res = mockMvc.perform(post("/api/v1/procurement/grns")
                        .header("Authorization", buyerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(grn2Body))
                .andExpect(status().isCreated())
                .andReturn();
        String grn2Id = objectMapper.readTree(grn2Res.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(post("/api/v1/procurement/grns/" + grn2Id + "/accept")
                        .header("Authorization", buyerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));

        mockMvc.perform(get("/api/v1/procurement/purchase-orders/" + poId)
                        .header("Authorization", buyerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FULLY_RECEIVED"));

        assertThat(receiptRepo.countByIntegrationStatus(ReceiptIntegrationStatus.PENDING)).isGreaterThanOrEqualTo(2);
        assertThat(outboxRepo.countByStatus(OutboxStatus.PENDING)).isGreaterThan(outboxBefore);

        // 10. Verify SQL-aggregated procurement analytics endpoint
        MvcResult analyticsRes = mockMvc.perform(get("/api/v1/procurement/analytics")
                        .header("Authorization", approverToken("mgr-1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.topSuppliers[0].supplierId").value("sup-1"))
                .andExpect(jsonPath("$.topSuppliers[0].orderCount").value(1))
                .andExpect(jsonPath("$.topSuppliers[0].totalValue").value(132.0))
                .andReturn();
        JsonNode analyticsJson = objectMapper.readTree(analyticsRes.getResponse().getContentAsString());
        assertThat(analyticsJson.get("totalPurchaseOrders").asLong()).isGreaterThanOrEqualTo(1L);
        assertThat(analyticsJson.get("fullyReceivedCount").asLong()).isGreaterThanOrEqualTo(1L);
        assertThat(analyticsJson.get("totalPurchaseOrderValue").asDouble()).isGreaterThanOrEqualTo(132.0);
        assertThat(analyticsJson.get("totalOutstandingQuantity").asDouble()).isGreaterThanOrEqualTo(0.0);
    }
}
