package com.stockflow.warehouse.dto;

import com.stockflow.warehouse.entity.WarehouseStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record WarehouseResponse(
        String id,
        String warehouseCode,
        String name,
        String description,
        String warehouseType,
        WarehouseStatus status,
        String addressLine1,
        String addressLine2,
        String city,
        String state,
        String postalCode,
        String countryCode,
        String timezone,
        String contactName,
        String contactEmail,
        String contactPhone,
        BigDecimal totalCapacity,
        String capacityUnit,
        Long version,
        Instant createdAt,
        Instant updatedAt,
        String createdBy,
        String updatedBy
) {}
