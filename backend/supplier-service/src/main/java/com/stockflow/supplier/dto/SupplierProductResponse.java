package com.stockflow.supplier.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record SupplierProductResponse(
        String id,
        String supplierId,
        String productId,
        String supplierSku,
        String supplierProductName,
        BigDecimal unitPrice,
        String currency,
        int minimumOrderQuantity,
        Integer leadTimeDays,
        boolean preferredSupplier,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
}
