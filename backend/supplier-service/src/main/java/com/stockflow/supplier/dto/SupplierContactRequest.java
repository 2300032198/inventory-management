package com.stockflow.supplier.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SupplierContactRequest(
        @NotBlank(message = "Contact name is required")
        @Size(max = 150)
        String name,

        @Size(max = 120)
        String designation,

        @NotBlank(message = "Email is required")
        @Email(message = "Must be a valid email address")
        @Size(max = 255)
        String email,

        @Size(max = 50)
        @Pattern(regexp = "^$|^[0-9+()\\-\\s]{5,50}$", message = "Phone number format is invalid")
        String phone,

        boolean primaryContact,

        Boolean active
) {
}
