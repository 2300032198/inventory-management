package com.stockflow.supplier.service;

import com.stockflow.supplier.config.SupplierProperties;
import com.stockflow.supplier.exception.SupplierException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/**
 * Validates external product references via ProductService REST API (never via DB access).
 * When validation is disabled (standalone tests/dev), accepts non-blank UUID/ID references.
 * Fails cleanly with 503 if ProductService is unavailable when validation is enabled.
 */
@Component
public class ProductReferenceClient {

    private static final Logger log = LoggerFactory.getLogger(ProductReferenceClient.class);

    private final boolean enabled;
    private final RestClient restClient;

    public ProductReferenceClient(SupplierProperties properties) {
        this.enabled = properties.productValidation().enabled();
        this.restClient = RestClient.builder()
                .baseUrl(properties.productValidation().baseUrl())
                .build();
    }

    public void validateProductExists(String productId, String authorizationHeader) {
        if (!enabled) {
            return;
        }
        try {
            restClient.get()
                    .uri("/api/v1/products/{id}", productId)
                    .headers(h -> {
                        if (authorizationHeader != null && !authorizationHeader.isBlank()) {
                            h.set(HttpHeaders.AUTHORIZATION, authorizationHeader);
                        }
                    })
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.NotFound ex) {
            throw new SupplierException(HttpStatus.BAD_REQUEST, "PRODUCT_REFERENCE_NOT_FOUND",
                    "Referenced product does not exist: " + productId);
        } catch (Exception ex) {
            log.warn("ProductService unreachable while validating productId={}: {}", productId, ex.getMessage());
            throw new SupplierException(HttpStatus.SERVICE_UNAVAILABLE, "PRODUCT_SERVICE_UNAVAILABLE",
                    "Unable to verify product reference because ProductService is unavailable.");
        }
    }
}
