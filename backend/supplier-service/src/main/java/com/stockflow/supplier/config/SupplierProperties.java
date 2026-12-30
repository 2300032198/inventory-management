package com.stockflow.supplier.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "stockflow.supplier")
public record SupplierProperties(
        Jwt jwt,
        Kafka kafka,
        ProductValidation productValidation
) {
    public record Jwt(String secret, String issuer) {
    }

    public record Kafka(boolean enabled, String topic, long outboxPollIntervalMs) {
    }

    public record ProductValidation(boolean enabled, String baseUrl) {
    }
}
