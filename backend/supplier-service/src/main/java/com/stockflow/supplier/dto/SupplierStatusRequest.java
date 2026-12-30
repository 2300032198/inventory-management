package com.stockflow.supplier.dto;

import com.stockflow.supplier.entity.SupplierStatus;
import jakarta.validation.constraints.NotNull;

public record SupplierStatusRequest(
        @NotNull(message = "Status is required")
        SupplierStatus status
) {
}
