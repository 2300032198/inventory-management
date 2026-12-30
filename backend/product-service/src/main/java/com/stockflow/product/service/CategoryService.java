package com.stockflow.product.service;

import com.stockflow.product.domain.Category;
import com.stockflow.product.dto.CategoryRequest;
import com.stockflow.product.dto.CategoryResponse;
import com.stockflow.product.event.ProductEventEnvelope;
import com.stockflow.product.event.ProductEventOutboxService;
import com.stockflow.product.exception.ProductException;
import com.stockflow.product.repository.CategoryRepository;
import com.stockflow.product.repository.ProductRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final ProductEventOutboxService outboxService;

    public CategoryService(
            CategoryRepository categoryRepository,
            ProductRepository productRepository,
            ProductEventOutboxService outboxService
    ) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.outboxService = outboxService;
    }

    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        String slug = resolveSlug(request.slug(), request.name());
        if (categoryRepository.existsBySlugIgnoreCase(slug)) {
            throw new ProductException(HttpStatus.CONFLICT, "CATEGORY_SLUG_EXISTS",
                    "A category with slug '" + slug + "' already exists.");
        }

        Category parent = resolveParent(request.parentCategoryId(), null);
        Category category = new Category(request.name(), slug, request.description(), parent);
        Category saved = categoryRepository.save(category);
        outboxService.enqueueCategoryEvent(ProductEventEnvelope.CATEGORY_CREATED, saved);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public CategoryResponse getById(String id) {
        return toResponse(findCategoryOrThrow(id));
    }

    @Transactional
    public CategoryResponse update(String id, CategoryRequest request) {
        Category category = findCategoryOrThrow(id);
        String slug = resolveSlug(request.slug(), request.name());
        if (categoryRepository.existsBySlugIgnoreCaseAndIdNot(slug, id)) {
            throw new ProductException(HttpStatus.CONFLICT, "CATEGORY_SLUG_EXISTS",
                    "A category with slug '" + slug + "' already exists.");
        }

        Category parent = resolveParent(request.parentCategoryId(), id);
        category.update(request.name(), slug, request.description(), parent, request.active());
        Category saved = categoryRepository.save(category);
        outboxService.enqueueCategoryEvent(ProductEventEnvelope.CATEGORY_UPDATED, saved);
        return toResponse(saved);
    }

    @Transactional
    public CategoryResponse deactivate(String id) {
        Category category = findCategoryOrThrow(id);
        if (categoryRepository.existsByParentCategoryIdAndActiveTrue(id)) {
            throw new ProductException(HttpStatus.CONFLICT, "CATEGORY_HAS_ACTIVE_CHILDREN",
                    "Cannot deactivate a category that still has active child categories.");
        }
        if (productRepository.existsByCategoryIdAndActiveTrue(id)) {
            throw new ProductException(HttpStatus.CONFLICT, "CATEGORY_HAS_ACTIVE_PRODUCTS",
                    "Cannot deactivate a category that still has active products assigned.");
        }
        category.deactivate();
        Category saved = categoryRepository.save(category);
        outboxService.enqueueCategoryEvent(ProductEventEnvelope.CATEGORY_UPDATED, saved);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> list(Boolean active) {
        List<Category> categories = (active == null)
                ? categoryRepository.findAllByOrderByNameAsc()
                : categoryRepository.findByActiveOrderByNameAsc(active);
        return categories.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse.TreeNode> getHierarchy(Boolean active) {
        List<Category> categories = (active == null)
                ? categoryRepository.findAllByOrderByNameAsc()
                : categoryRepository.findByActiveOrderByNameAsc(active);

        Map<String, List<Category>> childrenMap = new HashMap<>();
        List<Category> roots = new ArrayList<>();
        Set<String> includedIds = new HashSet<>();
        categories.forEach(c -> includedIds.add(c.getId()));

        for (Category cat : categories) {
            Category parent = cat.getParentCategory();
            if (parent == null || !includedIds.contains(parent.getId())) {
                roots.add(cat);
            } else {
                childrenMap.computeIfAbsent(parent.getId(), k -> new ArrayList<>()).add(cat);
            }
        }

        roots.sort(Comparator.comparing(Category::getName, String.CASE_INSENSITIVE_ORDER));
        return roots.stream().map(r -> buildNode(r, childrenMap)).toList();
    }

    public Category findCategoryOrThrow(String id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ProductException(HttpStatus.NOT_FOUND, "CATEGORY_NOT_FOUND",
                        "Category not found: " + id));
    }

    private CategoryResponse.TreeNode buildNode(Category cat, Map<String, List<Category>> childrenMap) {
        List<Category> kids = childrenMap.getOrDefault(cat.getId(), List.of());
        List<CategoryResponse.TreeNode> childNodes = kids.stream()
                .sorted(Comparator.comparing(Category::getName, String.CASE_INSENSITIVE_ORDER))
                .map(child -> buildNode(child, childrenMap))
                .toList();
        return new CategoryResponse.TreeNode(
                cat.getId(),
                cat.getName(),
                cat.getSlug(),
                cat.getDescription(),
                cat.getParentCategory() == null ? null : cat.getParentCategory().getId(),
                cat.isActive(),
                childNodes
        );
    }

    private Category resolveParent(String parentId, String selfId) {
        if (parentId == null || parentId.isBlank()) {
            return null;
        }
        if (selfId != null && selfId.equals(parentId)) {
            throw new ProductException(HttpStatus.BAD_REQUEST, "CATEGORY_CIRCULAR_PARENT",
                    "A category cannot be its own parent.");
        }
        Category parent = categoryRepository.findById(parentId.trim())
                .orElseThrow(() -> new ProductException(HttpStatus.BAD_REQUEST, "CATEGORY_PARENT_NOT_FOUND",
                        "Parent category does not exist: " + parentId));

        if (selfId != null) {
            Category cursor = parent;
            Set<String> visited = new HashSet<>();
            while (cursor != null) {
                if (selfId.equals(cursor.getId())) {
                    throw new ProductException(HttpStatus.BAD_REQUEST, "CATEGORY_CIRCULAR_PARENT",
                            "Invalid category hierarchy: circular parent relationship detected.");
                }
                if (!visited.add(cursor.getId())) {
                    break;
                }
                cursor = cursor.getParentCategory();
            }
        }
        return parent;
    }

    private String resolveSlug(String rawSlug, String name) {
        String source = (rawSlug == null || rawSlug.isBlank()) ? name : rawSlug;
        String slug = source.trim().toLowerCase()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        if (slug.isBlank()) {
            throw new ProductException(HttpStatus.BAD_REQUEST, "CATEGORY_SLUG_INVALID",
                    "Category slug must contain alphanumeric characters.");
        }
        return slug;
    }

    private CategoryResponse toResponse(Category c) {
        return new CategoryResponse(
                c.getId(),
                c.getName(),
                c.getSlug(),
                c.getDescription(),
                c.getParentCategory() == null ? null : c.getParentCategory().getId(),
                c.getParentCategory() == null ? null : c.getParentCategory().getName(),
                c.isActive(),
                c.getCreatedAt(),
                c.getUpdatedAt()
        );
    }
}
