package com.stockflow.warehouse;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockflow.warehouse.event.WarehouseEventEnvelope;
import com.stockflow.warehouse.repository.AisleRepository;
import com.stockflow.warehouse.repository.BinRepository;
import com.stockflow.warehouse.repository.OutboxEventRepository;
import com.stockflow.warehouse.repository.RackRepository;
import com.stockflow.warehouse.repository.ShelfRepository;
import com.stockflow.warehouse.repository.WarehouseRepository;
import com.stockflow.warehouse.repository.ZoneRepository;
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

import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WarehouseServiceIntegrationTest {

    private static final String TEST_SECRET =
            "dGVzdC1vbmx5LWp3dC1zaWduaW5nLWtleS1mb3Itc3RvY2tmbG93LW0xLXVuaXQtaW50ZWdyYXRpb24tdGVzdHM=";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private OutboxEventRepository outboxEventRepository;
    @Autowired private BinRepository binRepository;
    @Autowired private ShelfRepository shelfRepository;
    @Autowired private RackRepository rackRepository;
    @Autowired private AisleRepository aisleRepository;
    @Autowired private ZoneRepository zoneRepository;
    @Autowired private WarehouseRepository warehouseRepository;

    private String adminToken;
    private String viewerToken;

    @BeforeEach
    void setUp() {
        outboxEventRepository.deleteAll();
        binRepository.deleteAll();
        shelfRepository.deleteAll();
        rackRepository.deleteAll();
        aisleRepository.deleteAll();
        zoneRepository.deleteAll();
        warehouseRepository.deleteAll();

        adminToken = makeToken("admin-1", List.of("ROLE_ADMIN"), List.of("WAREHOUSES_VIEW", "LOCATIONS_VIEW"));
        viewerToken = makeToken("viewer-1", List.of("ROLE_VIEWER"), List.of("WAREHOUSES_VIEW", "LOCATIONS_VIEW"));
    }

    @Test
    void fullSixLevelHierarchyCanonicalPathLookupAndSafeDeactivation() throws Exception {
        String whId = postAndId("/api/v1/warehouses", Map.of(
                "warehouseCode", "wh01",
                "name", "Central DC",
                "warehouseType", "DISTRIBUTION",
                "addressLine1", "1 Logistics Blvd",
                "city", "Chicago",
                "countryCode", "US",
                "timezone", "America/Chicago",
                "totalCapacity", 5000,
                "capacityUnit", "PALLETS"
        ));

        // Duplicate warehouse code rejected
        mockMvc.perform(post("/api/v1/warehouses")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "warehouseCode", "WH01", "name", "Dup", "warehouseType", "STORAGE",
                                "addressLine1", "X", "city", "Y", "countryCode", "US", "timezone", "UTC"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WAREHOUSE_CODE_EXISTS"));

        String zoneId = postAndId("/api/v1/warehouses/" + whId + "/zones",
                Map.of("zoneCode", "z01", "name", "Main Storage", "zoneType", "STORAGE"));
        String aisleId = postAndId("/api/v1/warehouses/" + whId + "/zones/" + zoneId + "/aisles",
                Map.of("aisleCode", "a03", "name", "Aisle 3"));
        String rackId = postAndId("/api/v1/warehouses/" + whId + "/aisles/" + aisleId + "/racks",
                Map.of("rackCode", "r02", "name", "Rack 2"));
        String shelfId = postAndId("/api/v1/warehouses/" + whId + "/racks/" + rackId + "/shelves",
                Map.of("shelfCode", "s04", "name", "Shelf 4", "levelNumber", 4));

        mockMvc.perform(post("/api/v1/warehouses/" + whId + "/shelves/" + shelfId + "/bins")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "binCode", "b015",
                                "name", "Bin 15",
                                "barcode", "BIN-BC-015",
                                "binType", "STANDARD"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.locationPath").value("WH01-Z01-A03-R02-S04-B015"));

        // Duplicate barcode rejected
        mockMvc.perform(post("/api/v1/warehouses/" + whId + "/shelves/" + shelfId + "/bins")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "binCode", "b016", "name", "Bin 16", "barcode", "BIN-BC-015", "binType", "STANDARD"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BIN_BARCODE_EXISTS"));

        // Lookup by canonical path and barcode
        mockMvc.perform(get("/api/v1/warehouses/locations/by-path/WH01-Z01-A03-R02-S04-B015")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + viewerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.barcode").value("BIN-BC-015"));

        mockMvc.perform(get("/api/v1/warehouses/locations/by-barcode/BIN-BC-015")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + viewerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.locationPath").value("WH01-Z01-A03-R02-S04-B015"));

        // Bulk hierarchy retrieval
        mockMvc.perform(get("/api/v1/warehouses/" + whId + "/hierarchy")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + viewerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.zones[0].aisles[0].racks[0].shelves[0].bins[0].locationPath")
                        .value("WH01-Z01-A03-R02-S04-B015"));

        // Cannot deactivate warehouse with active zones
        mockMvc.perform(delete("/api/v1/warehouses/" + whId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WAREHOUSE_HAS_ACTIVE_ZONES"));

        assertThat(outboxEventRepository.findAll())
                .extracting("eventType")
                .contains(
                        WarehouseEventEnvelope.WAREHOUSE_CREATED,
                        WarehouseEventEnvelope.ZONE_CREATED,
                        WarehouseEventEnvelope.AISLE_CREATED,
                        WarehouseEventEnvelope.RACK_CREATED,
                        WarehouseEventEnvelope.SHELF_CREATED,
                        WarehouseEventEnvelope.BIN_CREATED
                );
    }

    @Test
    void unauthorizedAndForbiddenRejected() throws Exception {
        mockMvc.perform(get("/api/v1/warehouses")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/warehouses")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + viewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "warehouseCode", "WH99", "name", "X", "warehouseType", "STORAGE",
                                "addressLine1", "A", "city", "B", "countryCode", "US", "timezone", "UTC"))))
                .andExpect(status().isForbidden());
    }

    private String postAndId(String path, Map<String, Object> body) throws Exception {
        MvcResult res = mockMvc.perform(post(path)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asText();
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
