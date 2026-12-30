package com.stockflow.product.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @NotBlank(message = "Category name is required")
        @Size(max = 120, message = "Category name must not exceed 120 characters")
        String name,

        @Size(max = 140, message = "Slug must not exceed 140 characters")
        String slug,

        @Size(max = 500, message = "Description must not exceed 500 characters")
        String description,

        @Size(max = 36, message = "Parent category ID must be a valid identifier")
        String parentCategoryId,

        Boolean active
) {
}
