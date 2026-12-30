package com.stockflow.supplier.dto;

import com.stockflow.supplier.entity.SupplierStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SupplierRequest(
        @NotBlank(message = "Supplier code is required")
        @Size(max = 64, message = "Supplier code must not exceed 64 characters")
        @Pattern(regexp = "^[A-Za-z0-9._-]+$", message = "Supplier code may only contain letters, numbers, dots, underscores, and hyphens")
        String supplierCode,

        @NotBlank(message = "Legal name is required")
        @Size(max = 200, message = "Legal name must not exceed 200 characters")
        String legalName,

        @NotBlank(message = "Display name is required")
        @Size(max = 200, message = "Display name must not exceed 200 characters")
        String displayName,

        @Size(max = 1000)
        String description,

        @NotBlank(message = "Email is required")
        @Email(message = "Must be a valid email address")
        @Size(max = 255)
        String email,

        @Size(max = 50)
        @Pattern(regexp = "^$|^[0-9+()\\-\\s]{5,50}$", message = "Phone number format is invalid")
        String phone,

        @Size(max = 300)
        String website,

        @Size(max = 100)
        String taxIdentifier,

        @Size(max = 100)
        String registrationIdentifier,

        @Size(max = 100)
        String paymentTerms,

        @NotBlank(message = "Currency is required")
        @Pattern(regexp = "^[A-Za-z]{3}$", message = "Currency must be a 3-letter ISO code")
        String currency,

        @Min(value = 0, message = "Lead time days must be non-negative")
        Integer leadTimeDays,

        SupplierStatus status,

        @Size(max = 2000)
        String notes
) {
}
