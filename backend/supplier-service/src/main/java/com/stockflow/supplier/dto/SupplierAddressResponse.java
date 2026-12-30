package com.stockflow.supplier.dto;

import com.stockflow.supplier.entity.AddressType;

import java.time.Instant;

public record SupplierAddressResponse(
        String id,
        AddressType addressType,
        String addressLine1,
        String addressLine2,
        String city,
        String state,
        String postalCode,
        String countryCode,
        boolean primary,
        Instant createdAt,
        Instant updatedAt
) {
}
