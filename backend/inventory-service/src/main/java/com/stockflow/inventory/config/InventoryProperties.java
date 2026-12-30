package com.stockflow.inventory.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "stockflow.inventory")
public record InventoryProperties(
        Jwt jwt,
        Kafka kafka,
        ExternalValidation externalValidation,
        Expiry expiry
) {
    public record Jwt(String secret, String issuer) {}
    public record Kafka(boolean enabled, String topic, long outboxPollIntervalMs) {}
    public record ExternalValidation(boolean enabled, String productServiceUrl, String warehouseServiceUrl) {}
    public record Expiry(boolean enabled, long pollIntervalMs, int batchSize) {}
}
