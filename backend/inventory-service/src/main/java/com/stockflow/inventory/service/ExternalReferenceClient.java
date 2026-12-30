package com.stockflow.inventory.service;

import com.stockflow.inventory.config.InventoryProperties;
import com.stockflow.inventory.exception.InventoryException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/**
 * Validates product and warehouse references over REST BEFORE opening DB row locks.
 * Never accesses external microservice databases directly.
 */
@Component
public class ExternalReferenceClient {
    private static final Logger log = LoggerFactory.getLogger(ExternalReferenceClient.class);

    private final boolean enabled;
    private final RestClient productClient;
    private final RestClient warehouseClient;

    public ExternalReferenceClient(InventoryProperties properties) {
        this.enabled = properties.externalValidation().enabled();
        this.productClient = RestClient.builder().baseUrl(properties.externalValidation().productServiceUrl()).build();
        this.warehouseClient = RestClient.builder().baseUrl(properties.externalValidation().warehouseServiceUrl()).build();
    }

    public void validateProduct(String productId, String authHeader) {
        if (!enabled) return;
        try {
            productClient.get().uri("/api/v1/products/{id}", productId)
                    .headers(h -> { if (authHeader != null) h.set(HttpHeaders.AUTHORIZATION, authHeader); })
                    .retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.NotFound ex) {
            throw new InventoryException(HttpStatus.BAD_REQUEST, "PRODUCT_NOT_FOUND", "Product does not exist: " + productId);
        } catch (Exception ex) {
            log.warn("ProductService unreachable for productId={}: {}", productId, ex.getMessage());
            throw new InventoryException(HttpStatus.SERVICE_UNAVAILABLE, "PRODUCT_SERVICE_UNAVAILABLE",
                    "ProductService is unavailable for validation.");
        }
    }

    public void validateWarehouse(String warehouseId, String authHeader) {
        if (!enabled) return;
        try {
            warehouseClient.get().uri("/api/v1/warehouses/{id}", warehouseId)
                    .headers(h -> { if (authHeader != null) h.set(HttpHeaders.AUTHORIZATION, authHeader); })
                    .retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.NotFound ex) {
            throw new InventoryException(HttpStatus.BAD_REQUEST, "WAREHOUSE_NOT_FOUND", "Warehouse does not exist: " + warehouseId);
        } catch (Exception ex) {
            log.warn("WarehouseService unreachable for warehouseId={}: {}", warehouseId, ex.getMessage());
            throw new InventoryException(HttpStatus.SERVICE_UNAVAILABLE, "WAREHOUSE_SERVICE_UNAVAILABLE",
                    "WarehouseService is unavailable for validation.");
        }
    }
}
