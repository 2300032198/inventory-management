package com.stockflow.supplier.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record SupplierProductRequest(
        @NotBlank(message = "Product ID is required")
        @Size(max = 36)
        String productId,

        @Size(max = 64)
        String supplierSku,

        @Size(max = 200)
        String supplierProductName,

        @NotNull(message = "Unit price is required")
        @DecimalMin(value = "0.0", inclusive = true, message = "Unit price must be non-negative")
        BigDecimal unitPrice,

        @NotBlank(message = "Currency is required")
        @Pattern(regexp = "^[A-Za-z]{3}$", message = "Currency must be a 3-letter ISO code")
        String currency,

        @Min(value = 1, message = "Minimum order quantity must be at least 1")
        int minimumOrderQuantity,

        @Min(value = 0, message = "Lead time days must be non-negative")
        Integer leadTimeDays,

        boolean preferredSupplier,

        Boolean active
) {
}
