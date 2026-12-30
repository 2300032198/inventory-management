package com.stockflow.product.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "stockflow.product")
public record ProductProperties(
        Jwt jwt,
        Kafka kafka,
        Storage storage
) {
    public record Jwt(
            String secret,
            String issuer
    ) {
    }

    public record Kafka(
            boolean enabled,
            String topic,
            long outboxPollIntervalMs
    ) {
    }

    public record Storage(
            String localDir,
            String publicBaseUrl
    ) {
    }
}
