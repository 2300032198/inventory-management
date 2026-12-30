package com.stockflow.warehouse.dto;

import com.stockflow.warehouse.entity.WarehouseStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record WarehouseRequest(
        @NotBlank(message = "Warehouse code is required")
        @Size(max = 32)
        @Pattern(regexp = "^[A-Za-z0-9._-]+$", message = "Warehouse code may only contain letters, numbers, dots, underscores, and hyphens")
        String warehouseCode,

        @NotBlank(message = "Warehouse name is required")
        @Size(max = 200)
        String name,

        @Size(max = 1000)
        String description,

        @NotBlank(message = "Warehouse type is required")
        @Size(max = 40)
        String warehouseType,

        WarehouseStatus status,

        @NotBlank(message = "Address line 1 is required")
        @Size(max = 255)
        String addressLine1,

        @Size(max = 255)
        String addressLine2,

        @NotBlank(message = "City is required")
        @Size(max = 120)
        String city,

        @Size(max = 120)
        String state,

        @Size(max = 40)
        String postalCode,

        @NotBlank(message = "Country code is required")
        @Pattern(regexp = "^[A-Za-z]{2}$", message = "Country code must be a 2-letter ISO code")
        String countryCode,

        @NotBlank(message = "Timezone is required")
        @Size(max = 64)
        String timezone,

        @Size(max = 150)
        String contactName,

        @Email(message = "Contact email must be valid")
        @Size(max = 255)
        String contactEmail,

        @Size(max = 50)
        String contactPhone,

        @DecimalMin(value = "0.0", inclusive = true, message = "Total capacity must be non-negative")
        BigDecimal totalCapacity,

        @Size(max = 32)
        String capacityUnit
) {}
