package com.stockflow.supplier.dto;

import com.stockflow.supplier.entity.AddressType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SupplierAddressRequest(
        @NotNull(message = "Address type is required")
        AddressType addressType,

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

        boolean primary
) {
}
