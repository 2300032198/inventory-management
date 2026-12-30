package com.stockflow.product.dto;

import com.stockflow.product.domain.ProductType;

import java.time.Instant;

public record ProductResponse(
        String id,
        String name,
        String description,
        String sku,
        String barcode,
        String categoryId,
        String categoryName,
        String brand,
        String unitOfMeasure,
        ProductType productType,
        ImageMetadata image,
        boolean active,
        Instant createdAt,
        Instant updatedAt,
        String createdBy,
        String updatedBy
) {
    public record ImageMetadata(
            String storageKey,
            String url,
            String contentType,
            String fileName,
            Long sizeBytes
    ) {
    }
}
