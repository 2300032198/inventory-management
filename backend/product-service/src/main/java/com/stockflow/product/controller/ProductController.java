package com.stockflow.product.controller;

import com.stockflow.product.dto.PagedResponse;
import com.stockflow.product.dto.ProductRequest;
import com.stockflow.product.dto.ProductResponse;
import com.stockflow.product.security.StockFlowPrincipal;
import com.stockflow.product.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PRODUCTS_CREATE') or hasAuthority('PRODUCTS_WRITE')")
    public ResponseEntity<ProductResponse> create(
            @Valid @RequestBody ProductRequest request,
            @AuthenticationPrincipal StockFlowPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(productService.create(request, principal.userId()));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PRODUCTS_READ')")
    public ResponseEntity<PagedResponse<ProductResponse>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String categoryId,
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) String brand,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir
    ) {
        return ResponseEntity.ok(
                productService.list(search, categoryId, active, brand, page, size, sortBy, sortDir)
        );
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PRODUCTS_READ')")
    public ResponseEntity<ProductResponse> getById(@PathVariable String id) {
        return ResponseEntity.ok(productService.getById(id));
    }

    @GetMapping("/sku/{sku}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PRODUCTS_READ')")
    public ResponseEntity<ProductResponse> getBySku(@PathVariable String sku) {
        return ResponseEntity.ok(productService.getBySku(sku));
    }

    @GetMapping("/barcode/{barcode}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PRODUCTS_READ')")
    public ResponseEntity<ProductResponse> getByBarcode(@PathVariable String barcode) {
        return ResponseEntity.ok(productService.getByBarcode(barcode));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PRODUCTS_UPDATE') or hasAuthority('PRODUCTS_WRITE')")
    public ResponseEntity<ProductResponse> update(
            @PathVariable String id,
            @Valid @RequestBody ProductRequest request,
            @AuthenticationPrincipal StockFlowPrincipal principal
    ) {
        return ResponseEntity.ok(productService.update(id, request, principal.userId()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PRODUCTS_DELETE') or hasAuthority('PRODUCTS_WRITE')")
    public ResponseEntity<ProductResponse> deactivate(
            @PathVariable String id,
            @AuthenticationPrincipal StockFlowPrincipal principal
    ) {
        return ResponseEntity.ok(productService.deactivate(id, principal.userId()));
    }

    @PostMapping(value = "/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PRODUCTS_UPDATE') or hasAuthority('PRODUCTS_WRITE')")
    public ResponseEntity<ProductResponse> uploadImage(
            @PathVariable String id,
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal StockFlowPrincipal principal
    ) {
        return ResponseEntity.ok(productService.uploadImage(id, file, principal.userId()));
    }

    @GetMapping("/images/{storageKey}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PRODUCTS_READ')")
    public ResponseEntity<Resource> getImage(@PathVariable String storageKey) {
        Resource resource = productService.loadImage(storageKey);
        MediaType mediaType = MediaTypeFactory.getMediaType(storageKey)
                .orElse(MediaType.APPLICATION_OCTET_STREAM);
        return ResponseEntity.ok().contentType(mediaType).body(resource);
    }
}
