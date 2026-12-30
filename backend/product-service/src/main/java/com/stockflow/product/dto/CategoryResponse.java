package com.stockflow.product.dto;

import java.time.Instant;
import java.util.List;

public record CategoryResponse(
        String id,
        String name,
        String slug,
        String description,
        String parentCategoryId,
        String parentCategoryName,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
    public record TreeNode(
            String id,
            String name,
            String slug,
            String description,
            String parentCategoryId,
            boolean active,
            List<TreeNode> children
    ) {
    }
}
