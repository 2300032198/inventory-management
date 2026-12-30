package com.stockflow.supplier;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockflow.supplier.event.SupplierEventEnvelope;
import com.stockflow.supplier.repository.OutboxEventRepository;
import com.stockflow.supplier.repository.SupplierAddressRepository;
import com.stockflow.supplier.repository.SupplierContactRepository;
import com.stockflow.supplier.repository.SupplierProductRepository;
import com.stockflow.supplier.repository.SupplierRepository;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SupplierServiceIntegrationTest {

    private static final String TEST_SECRET =
            "dGVzdC1vbmx5LWp3dC1zaWduaW5nLWtleS1mb3Itc3RvY2tmbG93LW0xLXVuaXQtaW50ZWdyYXRpb24tdGVzdHM=";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private SupplierRepository supplierRepository;
    @Autowired private SupplierAddressRepository addressRepository;
    @Autowired private SupplierContactRepository contactRepository;
    @Autowired private SupplierProductRepository productRepository;
    @Autowired private OutboxEventRepository outboxEventRepository;

    private String adminToken;
    private String viewerToken;

    @BeforeEach
    void setUp() {
        outboxEventRepository.deleteAll();
        productRepository.deleteAll();
        contactRepository.deleteAll();
        addressRepository.deleteAll();
        supplierRepository.deleteAll();

        adminToken = makeToken("admin-1", List.of("ROLE_ADMIN"), List.of("SUPPLIERS_VIEW"));
        viewerToken = makeToken("viewer-1", List.of("ROLE_VIEWER"), List.of("SUPPLIERS_VIEW"));
    }

    @Test
    void supplierLifecycleAddressesContactsProductsAndOutbox() throws Exception {
        MvcResult createRes = mockMvc.perform(post("/api/v1/suppliers")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "supplierCode", "sup-100",
                                "legalName", "Acme Global Supplies LLC",
                                "displayName", "Acme Supplies",
                                "email", "orders@acme.test",
                                "currency", "usd",
                                "leadTimeDays", 7,
                                "status", "ACTIVE"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.supplierCode").value("SUP-100"))
                .andExpect(jsonPath("$.currency").value("USD"))
                .andExpect(jsonPath("$.eligibleForProcurement").value(true))
                .andReturn();
        String supplierId = objectMapper.readTree(createRes.getResponse().getContentAsString()).get("id").asText();

        // Duplicate code rejected
        mockMvc.perform(post("/api/v1/suppliers")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "supplierCode", "SUP-100",
                                "legalName", "Other Corp",
                                "displayName", "Other",
                                "email", "other@acme.test",
                                "currency", "USD"
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SUPPLIER_CODE_EXISTS"));

        // Primary contact enforcement
        mockMvc.perform(post("/api/v1/suppliers/" + supplierId + "/contacts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Jane Doe", "email", "jane@acme.test", "primaryContact", true))))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/suppliers/" + supplierId + "/contacts")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "John Smith", "email", "john@acme.test", "primaryContact", true))))
                .andExpect(status().isCreated());
        long primaryContacts = contactRepository.findBySupplierIdOrderByPrimaryContactDescNameAsc(supplierId)
                .stream().filter(c -> c.isPrimaryContact()).count();
        assertThat(primaryContacts).isEqualTo(1);

        // Link preferred product
        mockMvc.perform(post("/api/v1/suppliers/" + supplierId + "/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "productId", "prod-uuid-1",
                                "supplierSku", "ACME-P1",
                                "unitPrice", 24.50,
                                "currency", "USD",
                                "minimumOrderQuantity", 10,
                                "preferredSupplier", true
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.preferredSupplier").value(true));

        // Add address & filter by country
        mockMvc.perform(post("/api/v1/suppliers/" + supplierId + "/addresses")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "addressType", "REGISTERED",
                                "addressLine1", "100 Harbor Way",
                                "city", "Seattle",
                                "countryCode", "US",
                                "primary", true
                        ))))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/suppliers")
                        .param("country", "US")
                        .param("search", "acme")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + viewerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        // Suspend makes ineligible for procurement
        mockMvc.perform(patch("/api/v1/suppliers/" + supplierId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "SUSPENDED"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eligibleForProcurement").value(false));

        assertThat(outboxEventRepository.findAll())
                .extracting("eventType")
                .contains(
                        SupplierEventEnvelope.SUPPLIER_CREATED,
                        SupplierEventEnvelope.SUPPLIER_PRODUCT_LINKED,
                        SupplierEventEnvelope.SUPPLIER_SUSPENDED
                );
    }

    @Test
    void unauthorizedAndForbiddenRejected() throws Exception {
        mockMvc.perform(get("/api/v1/suppliers"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/suppliers")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + viewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "supplierCode", "SUP-9", "legalName", "X", "displayName", "X",
                                "email", "x@y.com", "currency", "USD"))))
                .andExpect(status().isForbidden());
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
