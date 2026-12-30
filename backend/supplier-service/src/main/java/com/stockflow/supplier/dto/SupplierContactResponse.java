package com.stockflow.supplier.dto;

import java.time.Instant;

public record SupplierContactResponse(
        String id,
        String name,
        String designation,
        String email,
        String phone,
        boolean primaryContact,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
}
