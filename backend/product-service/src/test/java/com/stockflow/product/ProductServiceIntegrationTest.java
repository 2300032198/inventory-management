package com.stockflow.product;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockflow.product.event.ProductEventEnvelope;
import com.stockflow.product.repository.CategoryRepository;
import com.stockflow.product.repository.OutboxEventRepository;
import com.stockflow.product.repository.ProductRepository;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProductServiceIntegrationTest {

    private static final String TEST_SECRET =
            "dGVzdC1vbmx5LWp3dC1zaWduaW5nLWtleS1mb3Itc3RvY2tmbG93LW0xLXVuaXQtaW50ZWdyYXRpb24tdGVzdHM=";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private ProductRepository productRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private OutboxEventRepository outboxEventRepository;

    private String adminToken;
    private String viewerToken;

    @BeforeEach
    void setUp() {
        outboxEventRepository.deleteAll();
        productRepository.deleteAll();
        categoryRepository.deleteAll();

        adminToken = makeToken("admin-1", "admin@test.local",
                List.of("ROLE_ADMIN"),
                List.of("PRODUCTS_READ", "PRODUCTS_CREATE", "PRODUCTS_UPDATE", "PRODUCTS_DELETE", "CATEGORIES_MANAGE"));
        viewerToken = makeToken("viewer-1", "viewer@test.local",
                List.of("ROLE_VIEWER"),
                List.of("PRODUCTS_READ"));
    }

    @Test
    void categoryCrudHierarchyAndCircularParentRejection() throws Exception {
        String parentId = createCategory("Electronics", "electronics", null);
        String childId = createCategory("Scanners", "scanners", parentId);

        mockMvc.perform(get("/api/v1/categories/hierarchy")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + viewerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Electronics"))
                .andExpect(jsonPath("$[0].children[0].name").value("Scanners"));

        // Circular parent: set parent's parent to child
        mockMvc.perform(put("/api/v1/categories/" + parentId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Electronics",
                                "slug", "electronics",
                                "parentCategoryId", childId
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CATEGORY_CIRCULAR_PARENT"));

        assertThat(outboxEventRepository.findAll())
                .extracting("eventType")
                .contains(ProductEventEnvelope.CATEGORY_CREATED);
    }

    @Test
    void productCrudUniquenessSearchFilterPaginateAndOutbox() throws Exception {
        String catId = createCategory("Hardware", "hardware", null);

        MvcResult createRes = mockMvc.perform(post("/api/v1/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Handheld Scanner Pro",
                                "sku", "sf-scn-100",
                                "barcode", "123456789012",
                                "categoryId", catId,
                                "brand", "Zebra",
                                "unitOfMeasure", "each",
                                "productType", "PHYSICAL"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sku").value("SF-SCN-100"))
                .andExpect(jsonPath("$.unitOfMeasure").value("EACH"))
                .andReturn();

        JsonNode created = objectMapper.readTree(createRes.getResponse().getContentAsString());
        String productId = created.get("id").asText();

        // Duplicate SKU rejected
        mockMvc.perform(post("/api/v1/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Another Scanner",
                                "sku", "SF-SCN-100",
                                "categoryId", catId,
                                "unitOfMeasure", "EACH",
                                "productType", "PHYSICAL"
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PRODUCT_SKU_EXISTS"));

        // Duplicate Barcode rejected
        mockMvc.perform(post("/api/v1/products")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Another Scanner",
                                "sku", "SF-SCN-101",
                                "barcode", "123456789012",
                                "categoryId", catId,
                                "unitOfMeasure", "EACH",
                                "productType", "PHYSICAL"
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PRODUCT_BARCODE_EXISTS"));

        // Lookup by SKU & Barcode
        mockMvc.perform(get("/api/v1/products/sku/SF-SCN-100")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + viewerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(productId));

        mockMvc.perform(get("/api/v1/products/barcode/123456789012")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + viewerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(productId));

        // Search + Filter + Paginate + Sort
        mockMvc.perform(get("/api/v1/products")
                        .param("search", "scanner")
                        .param("categoryId", catId)
                        .param("brand", "zebra")
                        .param("active", "true")
                        .param("page", "0")
                        .param("size", "5")
                        .param("sortBy", "name")
                        .param("sortDir", "asc")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + viewerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].sku").value("SF-SCN-100"));

        // Update
        mockMvc.perform(put("/api/v1/products/" + productId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Handheld Scanner Pro v2",
                                "sku", "SF-SCN-100",
                                "barcode", "123456789012",
                                "categoryId", catId,
                                "brand", "Zebra",
                                "unitOfMeasure", "EACH",
                                "productType", "PHYSICAL",
                                "active", true
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Handheld Scanner Pro v2"));

        // Soft-delete / Deactivate
        mockMvc.perform(delete("/api/v1/products/" + productId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        assertThat(outboxEventRepository.findAll())
                .extracting("eventType")
                .contains(
                        ProductEventEnvelope.PRODUCT_CREATED,
                        ProductEventEnvelope.PRODUCT_UPDATED,
                        ProductEventEnvelope.PRODUCT_DEACTIVATED
                );
    }

    @Test
    void unauthorizedAndForbiddenRequestsRejected() throws Exception {
        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_UNAUTHORIZED"));

        mockMvc.perform(post("/api/v1/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + viewerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "Forbidden Cat"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("AUTH_FORBIDDEN"));
    }

    private String createCategory(String name, String slug, String parentId) throws Exception {
        Map<String, Object> body = parentId == null
                ? Map.of("name", name, "slug", slug)
                : Map.of("name", name, "slug", slug, "parentCategoryId", parentId);

        MvcResult res = mockMvc.perform(post("/api/v1/categories")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asText();
    }

    private String makeToken(String userId, String email, List<String> roles, List<String> perms) {
        return Jwts.builder()
                .subject(userId)
                .issuer("stockflow-auth")
                .claim("email", email)
                .claim("roles", roles)
                .claim("perms", perms)
                .issuedAt(Date.from(Instant.now()))
                .expiration(Date.from(Instant.now().plusSeconds(300)))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(TEST_SECRET)), Jwts.SIG.HS256)
                .compact();
    }
}
