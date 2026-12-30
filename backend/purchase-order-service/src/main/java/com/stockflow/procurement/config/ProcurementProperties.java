package com.stockflow.procurement.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

@ConfigurationProperties(prefix = "stockflow.procurement")
public record ProcurementProperties(
        Jwt jwt,
        Kafka kafka,
        External external,
        Approval approval,
        ReceiptRetry receiptRetry
) {
    public record Jwt(String secret, String issuer) {}
    public record Kafka(boolean enabled, String topic, long outboxPollIntervalMs) {}
    public record External(
            boolean validationEnabled,
            boolean inventoryDispatchEnabled,
            String productServiceUrl,
            String supplierServiceUrl,
            String warehouseServiceUrl,
            String inventoryServiceUrl
    ) {}
    public record Approval(
            boolean preventSelfApproval,
            BigDecimal managerApprovalThreshold,
            boolean allowOverReceipt
    ) {}
    public record ReceiptRetry(boolean enabled, long pollIntervalMs, int maxRetries) {}
}
