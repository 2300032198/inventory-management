package com.stockflow.warehouse.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "stockflow.warehouse")
public record WarehouseProperties(
        Jwt jwt,
        Kafka kafka
) {
    public record Jwt(String secret, String issuer) {}
    public record Kafka(boolean enabled, String topic, long outboxPollIntervalMs) {}
}
