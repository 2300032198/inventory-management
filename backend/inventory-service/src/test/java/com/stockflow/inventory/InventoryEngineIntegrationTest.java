package com.stockflow.inventory;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockflow.inventory.event.InventoryEventEnvelope;
import com.stockflow.inventory.repository.IdempotencyRecordRepository;
import com.stockflow.inventory.repository.InventoryBalanceRepository;
import com.stockflow.inventory.repository.InventoryOutboxEventRepository;
import com.stockflow.inventory.repository.InventoryPolicyRepository;
import com.stockflow.inventory.repository.InventoryReconciliationRepository;
import com.stockflow.inventory.repository.InventoryReservationItemRepository;
import com.stockflow.inventory.repository.InventoryReservationRepository;
import com.stockflow.inventory.repository.StockLedgerRepository;
import com.stockflow.inventory.repository.StockTransferItemRepository;
import com.stockflow.inventory.repository.StockTransferRepository;
import com.stockflow.inventory.service.ReservationService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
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
class InventoryEngineIntegrationTest {

    private static final String TEST_SECRET =
            "dGVzdC1vbmx5LWp3dC1zaWduaW5nLWtleS1mb3Itc3RvY2tmbG93LW0xLXVuaXQtaW50ZWdyYXRpb24tdGVzdHM=";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private InventoryBalanceRepository balanceRepo;
    @Autowired private StockLedgerRepository ledgerRepo;
    @Autowired private InventoryReservationItemRepository resItemRepo;
    @Autowired private InventoryReservationRepository resRepo;
    @Autowired private StockTransferItemRepository transferItemRepo;
    @Autowired private StockTransferRepository transferRepo;
    @Autowired private InventoryPolicyRepository policyRepo;
    @Autowired private InventoryReconciliationRepository reconRepo;
    @Autowired private IdempotencyRecordRepository idempotencyRepo;
    @Autowired private InventoryOutboxEventRepository outboxRepo;
    @Autowired private ReservationService reservationService;

    private String adminToken;
    private String viewerToken;

    @BeforeEach
    void setUp() {
        outboxRepo.deleteAll();
        idempotencyRepo.deleteAll();
        reconRepo.deleteAll();
        policyRepo.deleteAll();
        transferItemRepo.deleteAll();
        transferRepo.deleteAll();
        resItemRepo.deleteAll();
        resRepo.deleteAll();
        ledgerRepo.deleteAll();
        balanceRepo.deleteAll();

        adminToken = makeToken("admin-1", List.of("ROLE_ADMIN"), List.of("INVENTORY_VIEW"));
        viewerToken = makeToken("viewer-1", List.of("ROLE_VIEWER"), List.of("INVENTORY_VIEW"));
    }

    @Test
    void fullReceiptIssueAdjustReservationTransferReconciliationAndLowStockFlow() throws Exception {
        // Low-stock policy (reorder point = 25)
        mockMvc.perform(post("/api/v1/inventory/policies")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "productId", "prod-1", "warehouseId", "wh-1",
                                "minimumQuantity", 10, "reorderPoint", 25, "safetyStock", 5))))
                .andExpect(status().isCreated());

        // Opening balance (idempotent)
        String receiptBody = objectMapper.writeValueAsString(Map.of(
                "productId", "prod-1", "warehouseId", "wh-1", "binId", "bin-a",
                "quantity", 100, "unitOfMeasure", "EACH", "openingBalance", true, "reasonCode", "INIT"));

        mockMvc.perform(post("/api/v1/inventory/receipts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header("Idempotency-Key", "idem-open-1")
                        .contentType(MediaType.APPLICATION_JSON).content(receiptBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.onHandQuantity").value(100.0))
                .andExpect(jsonPath("$.availableQuantity").value(100.0));

        // Retry with same key & payload returns original result without double-counting
        mockMvc.perform(post("/api/v1/inventory/receipts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header("Idempotency-Key", "idem-open-1")
                        .contentType(MediaType.APPLICATION_JSON).content(receiptBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.onHandQuantity").value(100.0));

        // Same key with different payload -> 409
        mockMvc.perform(post("/api/v1/inventory/receipts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .header("Idempotency-Key", "idem-open-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "productId", "prod-1", "warehouseId", "wh-1", "binId", "bin-a",
                                "quantity", 50, "unitOfMeasure", "EACH"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REUSED_DIFFERENT_PAYLOAD"));

        // Incompatible unit -> 422
        mockMvc.perform(post("/api/v1/inventory/receipts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "productId", "prod-1", "warehouseId", "wh-1", "binId", "bin-a",
                                "quantity", 5, "unitOfMeasure", "BOX"))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("UNIT_MISMATCH"));

        // Issue 20 -> onHand 80, available 80
        mockMvc.perform(post("/api/v1/inventory/issues")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "productId", "prod-1", "warehouseId", "wh-1", "binId", "bin-a",
                                "quantity", 20, "unitOfMeasure", "EACH"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.onHandQuantity").value(80.0));

        // Adjust -5 -> onHand 75
        mockMvc.perform(post("/api/v1/inventory/adjustments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "productId", "prod-1", "warehouseId", "wh-1", "binId", "bin-a",
                                "quantityDelta", -5, "unitOfMeasure", "EACH", "reasonCode", "CYCLE_COUNT"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.onHandQuantity").value(75.0));

        // Reserve 30 -> onHand 75, reserved 30, available 45
        MvcResult resResult = mockMvc.perform(post("/api/v1/inventory/reservations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "referenceType", "ORDER", "referenceId", "ORD-1",
                                "items", List.of(Map.of(
                                        "productId", "prod-1", "warehouseId", "wh-1", "binId", "bin-a",
                                        "quantity", 30, "unitOfMeasure", "EACH"))))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode resJson = objectMapper.readTree(resResult.getResponse().getContentAsString());
        String resId = resJson.get("id").asText();
        String resItemId = resJson.get("items").get(0).get("id").asText();

        // Partial release 10 -> reserved 20, available 55, onHand still 75
        mockMvc.perform(post("/api/v1/inventory/reservations/" + resId + "/release")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "items", List.of(Map.of("reservationItemId", resItemId, "quantity", 10))))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].remainingQuantity").value(20.0));

        // Consume remaining 20 -> onHand 55, reserved 0, available 55
        mockMvc.perform(post("/api/v1/inventory/reservations/" + resId + "/consume")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONSUMED"));

        // Transfer 40 from bin-a (wh-1) to bin-b (wh-2) -> leaves 15 in wh-1 (triggers StockLow <= 25!)
        MvcResult trfCreate = mockMvc.perform(post("/api/v1/inventory/transfers")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "sourceWarehouseId", "wh-1", "destinationWarehouseId", "wh-2",
                                "reason", "Rebalance",
                                "items", List.of(Map.of(
                                        "productId", "prod-1", "sourceBinId", "bin-a", "destinationBinId", "bin-b",
                                        "quantity", 40, "unitOfMeasure", "EACH"))))))
                .andExpect(status().isCreated()).andReturn();
        JsonNode trfJson = objectMapper.readTree(trfCreate.getResponse().getContentAsString());
        String trfId = trfJson.get("id").asText();
        String trfItemId = trfJson.get("items").get(0).get("id").asText();

        mockMvc.perform(post("/api/v1/inventory/transfers/" + trfId + "/request")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)).andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/inventory/transfers/" + trfId + "/approve")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)).andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/inventory/transfers/" + trfId + "/dispatch")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_TRANSIT"))
                .andExpect(jsonPath("$.items[0].inTransitQuantity").value(40.0));

        // Partial receipt 25
        mockMvc.perform(post("/api/v1/inventory/transfers/" + trfId + "/receive")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "items", List.of(Map.of("transferItemId", trfItemId, "receivedQuantity", 25))))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PARTIALLY_RECEIVED"))
                .andExpect(jsonPath("$.items[0].inTransitQuantity").value(15.0));

        // Final receipt 15
        mockMvc.perform(post("/api/v1/inventory/transfers/" + trfId + "/receive")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "items", List.of(Map.of("transferItemId", trfItemId, "receivedQuantity", 15))))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        // Reconciliation should report 0 mismatches
        mockMvc.perform(post("/api/v1/inventory/reconciliation")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("scope", "FULL"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("MATCHED"))
                .andExpect(jsonPath("$.mismatchCount").value(0));

        assertThat(balanceRepo.findByProductIdAndBinId("prod-1", "bin-a").orElseThrow().getOnHandQuantity())
                .isEqualByComparingTo(new BigDecimal("15.0000"));
        assertThat(balanceRepo.findByProductIdAndBinId("prod-1", "bin-b").orElseThrow().getOnHandQuantity())
                .isEqualByComparingTo(new BigDecimal("40.0000"));

        assertThat(outboxRepo.findAll()).extracting("eventType").contains(
                InventoryEventEnvelope.STOCK_RECEIVED,
                InventoryEventEnvelope.STOCK_ISSUED,
                InventoryEventEnvelope.STOCK_ADJUSTED,
                InventoryEventEnvelope.STOCK_RESERVED,
                InventoryEventEnvelope.STOCK_RESERVATION_RELEASED,
                InventoryEventEnvelope.STOCK_RESERVATION_CONSUMED,
                InventoryEventEnvelope.STOCK_TRANSFER_DISPATCHED,
                InventoryEventEnvelope.STOCK_TRANSFER_RECEIVED,
                InventoryEventEnvelope.STOCK_TRANSFER_COMPLETED,
                InventoryEventEnvelope.STOCK_LOW,
                InventoryEventEnvelope.STOCK_RECONCILED
        );
    }

    @Test
    void unauthorizedAndForbiddenRejected() throws Exception {
        mockMvc.perform(get("/api/v1/inventory/balances")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/inventory/receipts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + viewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "productId", "p1", "warehouseId", "w1", "binId", "b1",
                                "quantity", 10, "unitOfMeasure", "EACH"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void expiredReservationReleasesRemainingStock() throws Exception {
        mockMvc.perform(post("/api/v1/inventory/receipts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "productId", "p-exp", "warehouseId", "w1", "binId", "b-exp",
                                "quantity", 10, "unitOfMeasure", "EACH"))))
                .andExpect(status().isCreated());

        MvcResult resResult = mockMvc.perform(post("/api/v1/inventory/reservations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "referenceType", "ORDER", "referenceId", "ORD-EXP",
                                "expiresAt", Instant.now().minusSeconds(60).toString(),
                                "items", List.of(Map.of(
                                        "productId", "p-exp", "warehouseId", "w1", "binId", "b-exp",
                                        "quantity", 6, "unitOfMeasure", "EACH"))))))
                .andExpect(status().isCreated()).andReturn();
        String resId = objectMapper.readTree(resResult.getResponse().getContentAsString()).get("id").asText();

        reservationService.expireReservation(resId, "system-expiry");

        var balance = balanceRepo.findByProductIdAndBinId("p-exp", "b-exp").orElseThrow();
        assertThat(balance.getOnHandQuantity()).isEqualByComparingTo(new BigDecimal("10.0000"));
        assertThat(balance.getReservedQuantity()).isEqualByComparingTo(new BigDecimal("0.0000"));
    }

    private String makeToken(String userId, List<String> roles, List<String> perms) {
        return Jwts.builder()
                .subject(userId)
                .issuer("stockflow-auth")
                .claim("email", userId + "@test.local")
                .claim("roles", roles)
                .claim("perms", perms)
                .issuedAt(Date.from(Instant.now()))
                .expiration(Date.from(Instant.now().plusSeconds(300)))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(TEST_SECRET)), Jwts.SIG.HS256)
                .compact();
    }
}
