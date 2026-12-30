package com.stockflow.notification.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "stockflow.notification")
public record NotificationProperties(Jwt jwt, Kafka kafka) {
    public record Jwt(String secret, String issuer) {}
    public record Kafka(boolean enabled, String inventoryTopic, String procurementTopic) {}
}
