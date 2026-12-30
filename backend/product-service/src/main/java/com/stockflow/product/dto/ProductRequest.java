package com.stockflow.product.dto;

import com.stockflow.product.domain.ProductType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ProductRequest(
        @NotBlank(message = "Product name is required")
        @Size(max = 200, message = "Product name must not exceed 200 characters")
        String name,

        @Size(max = 2000, message = "Description must not exceed 2000 characters")
        String description,

        @NotBlank(message = "SKU is required")
        @Size(max = 64, message = "SKU must not exceed 64 characters")
        @Pattern(regexp = "^[A-Za-z0-9._-]+$", message = "SKU may only contain letters, numbers, dots, underscores, and hyphens")
        String sku,

        @Size(max = 64, message = "Barcode must not exceed 64 characters")
        @Pattern(regexp = "^$|^[A-Za-z0-9-]+$", message = "Barcode may only contain letters, numbers, and hyphens")
        String barcode,

        @NotBlank(message = "Category is required")
        @Size(max = 36, message = "Category ID must be a valid identifier")
        String categoryId,

        @Size(max = 120, message = "Brand must not exceed 120 characters")
        String brand,

        @NotBlank(message = "Unit of measure is required")
        @Size(max = 32, message = "Unit of measure must not exceed 32 characters")
        String unitOfMeasure,

        @NotNull(message = "Product type is required")
        ProductType productType,

        @Size(max = 500, message = "Image URL must not exceed 500 characters")
        String imageUrl,

        @Size(max = 255, message = "Image file name must not exceed 255 characters")
        String imageFileName,

        @Size(max = 100, message = "Image content type must not exceed 100 characters")
        String imageContentType,

        Boolean active
) {
}
