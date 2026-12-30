package com.stockflow.procurement.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.stockflow.procurement.config.ProcurementProperties;
import com.stockflow.procurement.exception.ProcurementException;
import com.stockflow.procurement.security.CorrelationIdFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class ExternalProcurementClient {

    private static final Logger log = LoggerFactory.getLogger(ExternalProcurementClient.class);

    public record ProductRef(String id, String sku, String name, String unitOfMeasure, boolean active) {}
    public record SupplierRef(String id, String displayName, String status) {}
    public record WarehouseRef(String id, String name, String status) {}
    public record InventoryReceiptResult(String balanceId) {}

    private final ProcurementProperties properties;
    private final RestClient restClient;

    public ExternalProcurementClient(ProcurementProperties properties) {
        this.properties = properties;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    public ProductRef validateProduct(String productId, String bearerToken) {
        if (!isValidationEnabled()) {
            return new ProductRef(productId, null, null, "EACH", true);
        }
        String url = properties.external().productServiceUrl() + "/api/v1/products/" + productId;
        JsonNode body = getJson(url, bearerToken, "ProductService", productId);
        boolean active = body.path("active").asBoolean(true);
        if (!active) {
            throw new ProcurementException("PRODUCT_INACTIVE", "Product is inactive: " + productId, HttpStatus.UNPROCESSABLE_ENTITY);
        }
        return new ProductRef(
                body.path("id").asText(productId),
                body.path("sku").asText(null),
                body.path("name").asText(null),
                body.path("unitOfMeasure").asText("EACH"),
                active
        );
    }

    public SupplierRef validateSupplier(String supplierId, String bearerToken) {
        if (!isValidationEnabled()) {
            return new SupplierRef(supplierId, null, "ACTIVE");
        }
        String url = properties.external().supplierServiceUrl() + "/api/v1/suppliers/" + supplierId;
        JsonNode body = getJson(url, bearerToken, "SupplierService", supplierId);
        String status = body.path("status").asText("ACTIVE");
        if (!"ACTIVE".equalsIgnoreCase(status)) {
            throw new ProcurementException("SUPPLIER_NOT_ACTIVE", "Supplier is not eligible for procurement (status=" + status + ")", HttpStatus.UNPROCESSABLE_ENTITY);
        }
        String displayName = body.path("displayName").asText(body.path("legalName").asText(null));
        return new SupplierRef(body.path("id").asText(supplierId), displayName, status);
    }

    public WarehouseRef validateWarehouse(String warehouseId, String bearerToken) {
        if (!isValidationEnabled()) {
            return new WarehouseRef(warehouseId, null, "ACTIVE");
        }
        String url = properties.external().warehouseServiceUrl() + "/api/v1/warehouses/" + warehouseId;
        JsonNode body = getJson(url, bearerToken, "WarehouseService", warehouseId);
        String status = body.path("status").asText("ACTIVE");
        if (!"ACTIVE".equalsIgnoreCase(status)) {
            throw new ProcurementException("WAREHOUSE_NOT_ACTIVE", "Warehouse is not active (status=" + status + ")", HttpStatus.UNPROCESSABLE_ENTITY);
        }
        return new WarehouseRef(body.path("id").asText(warehouseId), body.path("name").asText(null), status);
    }

    public InventoryReceiptResult postInventoryReceipt(
            String productId,
            String warehouseId,
            String binId,
            BigDecimal quantity,
            String unitOfMeasure,
            String referenceId,
            String notes,
            String idempotencyKey,
            String bearerToken
    ) {
        String url = properties.external().inventoryServiceUrl() + "/api/v1/inventory/receipts";
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("productId", productId);
        body.put("warehouseId", warehouseId);
        body.put("binId", binId);
        body.put("quantity", quantity);
        body.put("unitOfMeasure", unitOfMeasure);
        body.put("referenceType", "GRN");
        body.put("referenceId", referenceId);
        body.put("reasonCode", "PURCHASE_RECEIPT");
        body.put("notes", notes == null ? "Goods receiving note acceptance" : notes);
        body.put("openingBalance", false);

        RestClient.RequestBodySpec spec = restClient.post()
                .uri(url)
                .contentType(MediaType.APPLICATION_JSON)
                .header("Idempotency-Key", idempotencyKey);

        String corr = MDC.get(CorrelationIdFilter.MDC_KEY);
        if (corr != null && !corr.isBlank()) {
            spec = spec.header(CorrelationIdFilter.HEADER_NAME, corr);
        }
        if (bearerToken != null && !bearerToken.isBlank()) {
            spec = spec.header(HttpHeaders.AUTHORIZATION, bearerToken.startsWith("Bearer ") ? bearerToken : "Bearer " + bearerToken);
        }

        JsonNode resp = spec.body(body).retrieve().body(JsonNode.class);
        String balanceId = resp != null && resp.hasNonNull("id") ? resp.get("id").asText() : null;
        return new InventoryReceiptResult(balanceId);
    }

    public boolean isInventoryDispatchEnabled() {
        return properties.external() != null && properties.external().inventoryDispatchEnabled();
    }

    private boolean isValidationEnabled() {
        return properties.external() != null && properties.external().validationEnabled();
    }

    private JsonNode getJson(String url, String bearerToken, String serviceName, String refId) {
        try {
            RestClient.RequestHeadersSpec<?> spec = restClient.get().uri(url);
            String corr = MDC.get(CorrelationIdFilter.MDC_KEY);
            if (corr != null && !corr.isBlank()) {
                spec = spec.header(CorrelationIdFilter.HEADER_NAME, corr);
            }
            if (bearerToken != null && !bearerToken.isBlank()) {
                spec = spec.header(HttpHeaders.AUTHORIZATION, bearerToken.startsWith("Bearer ") ? bearerToken : "Bearer " + bearerToken);
            }
            JsonNode body = spec.retrieve().body(JsonNode.class);
            if (body == null) {
                throw new ProcurementException("EXTERNAL_REF_ERROR", serviceName + " returned empty response for " + refId, HttpStatus.BAD_GATEWAY);
            }
            return body;
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 404) {
                throw new ProcurementException("REFERENCE_NOT_FOUND", serviceName + " reference not found: " + refId, HttpStatus.UNPROCESSABLE_ENTITY);
            }
            log.warn("{} validation error for id={} status={}", serviceName, refId, ex.getStatusCode());
            throw new ProcurementException("EXTERNAL_SERVICE_ERROR", serviceName + " validation failed (" + ex.getStatusCode().value() + ")", HttpStatus.BAD_GATEWAY);
        } catch (ProcurementException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("{} unreachable for id={}: {}", serviceName, refId, ex.getMessage());
            throw new ProcurementException("EXTERNAL_SERVICE_UNAVAILABLE", serviceName + " is unavailable", HttpStatus.SERVICE_UNAVAILABLE);
        }
    }
}
