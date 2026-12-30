package com.stockflow.product.service;

import com.stockflow.product.domain.Category;
import com.stockflow.product.domain.Product;
import com.stockflow.product.dto.PagedResponse;
import com.stockflow.product.dto.ProductRequest;
import com.stockflow.product.dto.ProductResponse;
import com.stockflow.product.event.ProductEventEnvelope;
import com.stockflow.product.event.ProductEventOutboxService;
import com.stockflow.product.exception.ProductException;
import com.stockflow.product.repository.ProductRepository;
import com.stockflow.product.repository.ProductSpecifications;
import com.stockflow.product.storage.ProductImageStorage;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.Set;

@Service
public class ProductService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "name", "sku", "brand", "createdAt", "updatedAt", "active", "unitOfMeasure"
    );

    private final ProductRepository productRepository;
    private final CategoryService categoryService;
    private final ProductEventOutboxService outboxService;
    private final ProductImageStorage imageStorage;

    public ProductService(
            ProductRepository productRepository,
            CategoryService categoryService,
            ProductEventOutboxService outboxService,
            ProductImageStorage imageStorage
    ) {
        this.productRepository = productRepository;
        this.categoryService = categoryService;
        this.outboxService = outboxService;
        this.imageStorage = imageStorage;
    }

    @Transactional
    public ProductResponse create(ProductRequest request, String actorId) {
        String sku = request.sku().trim().toUpperCase();
        String barcode = normalizeOptional(request.barcode());

        if (productRepository.existsBySkuIgnoreCase(sku)) {
            throw new ProductException(HttpStatus.CONFLICT, "PRODUCT_SKU_EXISTS",
                    "A product with SKU '" + sku + "' already exists.");
        }
        if (barcode != null && productRepository.existsByBarcode(barcode)) {
            throw new ProductException(HttpStatus.CONFLICT, "PRODUCT_BARCODE_EXISTS",
                    "A product with barcode '" + barcode + "' already exists.");
        }

        Category category = categoryService.findCategoryOrThrow(request.categoryId());
        if (!category.isActive()) {
            throw new ProductException(HttpStatus.BAD_REQUEST, "CATEGORY_INACTIVE",
                    "Cannot assign a product to an inactive category.");
        }

        Product product = new Product(
                request.name(),
                request.description(),
                sku,
                barcode,
                category,
                request.brand(),
                request.unitOfMeasure(),
                request.productType(),
                actorId
        );

        if (request.imageUrl() != null && !request.imageUrl().isBlank()) {
            product.updateImageMetadata(
                    null,
                    request.imageUrl(),
                    request.imageContentType(),
                    request.imageFileName(),
                    null,
                    actorId
            );
        }

        Product saved = productRepository.save(product);
        outboxService.enqueueProductEvent(ProductEventEnvelope.PRODUCT_CREATED, saved);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public ProductResponse getById(String id) {
        return toResponse(findProductOrThrow(id));
    }

    @Transactional(readOnly = true)
    public ProductResponse getBySku(String sku) {
        Product product = productRepository.findBySkuIgnoreCase(sku.trim())
                .orElseThrow(() -> new ProductException(HttpStatus.NOT_FOUND, "PRODUCT_NOT_FOUND",
                        "Product not found for SKU: " + sku));
        return toResponse(product);
    }

    @Transactional(readOnly = true)
    public ProductResponse getByBarcode(String barcode) {
        Product product = productRepository.findByBarcode(barcode.trim())
                .orElseThrow(() -> new ProductException(HttpStatus.NOT_FOUND, "PRODUCT_NOT_FOUND",
                        "Product not found for barcode: " + barcode));
        return toResponse(product);
    }

    @Transactional
    public ProductResponse update(String id, ProductRequest request, String actorId) {
        Product product = findProductOrThrow(id);
        String sku = request.sku().trim().toUpperCase();
        String barcode = normalizeOptional(request.barcode());

        if (productRepository.existsBySkuIgnoreCaseAndIdNot(sku, id)) {
            throw new ProductException(HttpStatus.CONFLICT, "PRODUCT_SKU_EXISTS",
                    "A product with SKU '" + sku + "' already exists.");
        }
        if (barcode != null && productRepository.existsByBarcodeAndIdNot(barcode, id)) {
            throw new ProductException(HttpStatus.CONFLICT, "PRODUCT_BARCODE_EXISTS",
                    "A product with barcode '" + barcode + "' already exists.");
        }

        Category category = categoryService.findCategoryOrThrow(request.categoryId());
        if (!category.isActive() && !category.getId().equals(product.getCategory().getId())) {
            throw new ProductException(HttpStatus.BAD_REQUEST, "CATEGORY_INACTIVE",
                    "Cannot move a product to an inactive category.");
        }

        product.updateDetails(
                request.name(),
                request.description(),
                sku,
                barcode,
                category,
                request.brand(),
                request.unitOfMeasure(),
                request.productType(),
                request.active(),
                actorId
        );

        if (request.imageUrl() != null) {
            product.updateImageMetadata(
                    product.getImageStorageKey(),
                    request.imageUrl(),
                    request.imageContentType(),
                    request.imageFileName(),
                    product.getImageSizeBytes(),
                    actorId
            );
        }

        Product saved = productRepository.save(product);
        outboxService.enqueueProductEvent(ProductEventEnvelope.PRODUCT_UPDATED, saved);
        return toResponse(saved);
    }

    @Transactional
    public ProductResponse deactivate(String id, String actorId) {
        Product product = findProductOrThrow(id);
        product.deactivate(actorId);
        Product saved = productRepository.save(product);
        outboxService.enqueueProductEvent(ProductEventEnvelope.PRODUCT_DEACTIVATED, saved);
        return toResponse(saved);
    }

    @Transactional
    public ProductResponse uploadImage(String id, MultipartFile file, String actorId) {
        Product product = findProductOrThrow(id);
        String previousKey = product.getImageStorageKey();
        ProductImageStorage.StoredImage stored = imageStorage.store(id, file);

        product.updateImageMetadata(
                stored.storageKey(),
                stored.url(),
                stored.contentType(),
                stored.fileName(),
                stored.sizeBytes(),
                actorId
        );
        Product saved = productRepository.save(product);
        if (previousKey != null && !previousKey.equals(stored.storageKey())) {
            imageStorage.delete(previousKey);
        }
        outboxService.enqueueProductEvent(ProductEventEnvelope.PRODUCT_UPDATED, saved);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public Resource loadImage(String storageKey) {
        return imageStorage.load(storageKey);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ProductResponse> list(
            String search,
            String categoryId,
            Boolean active,
            String brand,
            int page,
            int size,
            String sortBy,
            String sortDir
    ) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 100);
        String safeSortField = (sortBy != null && ALLOWED_SORT_FIELDS.contains(sortBy)) ? sortBy : "createdAt";
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(direction, safeSortField));

        Specification<Product> spec = ProductSpecifications.withFilters(search, categoryId, active, brand);
        Page<Product> result = productRepository.findAll(spec, pageable);

        return new PagedResponse<>(
                result.getContent().stream().map(this::toResponse).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                result.isFirst(),
                result.isLast()
        );
    }

    private Product findProductOrThrow(String id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ProductException(HttpStatus.NOT_FOUND, "PRODUCT_NOT_FOUND",
                        "Product not found: " + id));
    }

    private String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private ProductResponse toResponse(Product p) {
        ProductResponse.ImageMetadata image = null;
        if (p.getImageUrl() != null || p.getImageStorageKey() != null || p.getImageFileName() != null) {
            image = new ProductResponse.ImageMetadata(
                    p.getImageStorageKey(),
                    p.getImageUrl(),
                    p.getImageContentType(),
                    p.getImageFileName(),
                    p.getImageSizeBytes()
            );
        }
        return new ProductResponse(
                p.getId(),
                p.getName(),
                p.getDescription(),
                p.getSku(),
                p.getBarcode(),
                p.getCategory().getId(),
                p.getCategory().getName(),
                p.getBrand(),
                p.getUnitOfMeasure(),
                p.getProductType(),
                image,
                p.isActive(),
                p.getCreatedAt(),
                p.getUpdatedAt(),
                p.getCreatedBy(),
                p.getUpdatedBy()
        );
    }
}
