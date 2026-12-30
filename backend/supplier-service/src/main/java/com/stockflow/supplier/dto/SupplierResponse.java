package com.stockflow.supplier.dto;

import com.stockflow.supplier.entity.SupplierStatus;

import java.time.Instant;
import java.util.List;

public record SupplierResponse(
        String id,
        String supplierCode,
        String legalName,
        String displayName,
        String description,
        String email,
        String phone,
        String website,
        String taxIdentifier,
        String registrationIdentifier,
        String paymentTerms,
        String currency,
        Integer leadTimeDays,
        SupplierStatus status,
        boolean eligibleForProcurement,
        String notes,
        Long version,
        Instant createdAt,
        Instant updatedAt,
        String createdBy,
        String updatedBy,
        List<SupplierAddressResponse> addresses,
        List<SupplierContactResponse> contacts,
        List<SupplierProductResponse> products
) {
}
