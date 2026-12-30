package com.stockflow.product.controller;

import com.stockflow.product.dto.CategoryRequest;
import com.stockflow.product.dto.CategoryResponse;
import com.stockflow.product.dto.PagedResponse;
import com.stockflow.product.dto.ProductResponse;
import com.stockflow.product.service.CategoryService;
import com.stockflow.product.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/categories")
public class CategoryController {

    private final CategoryService categoryService;
    private final ProductService productService;

    public CategoryController(CategoryService categoryService, ProductService productService) {
        this.categoryService = categoryService;
        this.productService = productService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('CATEGORIES_MANAGE')")
    public ResponseEntity<CategoryResponse> create(@Valid @RequestBody CategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(categoryService.create(request));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PRODUCTS_READ')")
    public ResponseEntity<List<CategoryResponse>> list(
            @RequestParam(required = false) Boolean active
    ) {
        return ResponseEntity.ok(categoryService.list(active));
    }

    @GetMapping("/hierarchy")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PRODUCTS_READ')")
    public ResponseEntity<List<CategoryResponse.TreeNode>> hierarchy(
            @RequestParam(required = false) Boolean active
    ) {
        return ResponseEntity.ok(categoryService.getHierarchy(active));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PRODUCTS_READ')")
    public ResponseEntity<CategoryResponse> getById(@PathVariable String id) {
        return ResponseEntity.ok(categoryService.getById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('CATEGORIES_MANAGE')")
    public ResponseEntity<CategoryResponse> update(
            @PathVariable String id,
            @Valid @RequestBody CategoryRequest request
    ) {
        return ResponseEntity.ok(categoryService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('CATEGORIES_MANAGE')")
    public ResponseEntity<CategoryResponse> deactivate(@PathVariable String id) {
        return ResponseEntity.ok(categoryService.deactivate(id));
    }

    @GetMapping("/{id}/products")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PRODUCTS_READ')")
    public ResponseEntity<PagedResponse<ProductResponse>> listProducts(
            @PathVariable String id,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir
    ) {
        categoryService.getById(id); // validate category exists
        return ResponseEntity.ok(productService.list(null, id, active, null, page, size, sortBy, sortDir));
    }
}
