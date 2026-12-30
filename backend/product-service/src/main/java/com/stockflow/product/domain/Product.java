package com.stockflow.product.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "products")
public class Product {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(length = 2000)
    private String description;

    @Column(nullable = false, unique = true, length = 64)
    private String sku;

    @Column(unique = true, length = 64)
    private String barcode;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(length = 120)
    private String brand;

    @Column(name = "unit_of_measure", nullable = false, length = 32)
    private String unitOfMeasure;

    @Enumerated(EnumType.STRING)
    @Column(name = "product_type", nullable = false, length = 32)
    private ProductType productType;

    @Column(name = "image_storage_key", length = 255)
    private String imageStorageKey;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(name = "image_content_type", length = 100)
    private String imageContentType;

    @Column(name = "image_file_name", length = 255)
    private String imageFileName;

    @Column(name = "image_size_bytes")
    private Long imageSizeBytes;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "created_by", length = 36)
    private String createdBy;

    @Column(name = "updated_by", length = 36)
    private String updatedBy;

    protected Product() {
    }

    public Product(
            String name,
            String description,
            String sku,
            String barcode,
            Category category,
            String brand,
            String unitOfMeasure,
            ProductType productType,
            String createdBy
    ) {
        this.id = UUID.randomUUID().toString();
        this.name = name.trim();
        this.description = normalizeOptional(description);
        this.sku = sku.trim().toUpperCase();
        this.barcode = normalizeOptional(barcode);
        this.category = category;
        this.brand = normalizeOptional(brand);
        this.unitOfMeasure = unitOfMeasure.trim().toUpperCase();
        this.productType = productType;
        this.active = true;
        this.createdBy = createdBy;
        this.updatedBy = createdBy;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (this.id == null) {
            this.id = UUID.randomUUID().toString();
        }
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public void updateDetails(
            String name,
            String description,
            String sku,
            String barcode,
            Category category,
            String brand,
            String unitOfMeasure,
            ProductType productType,
            Boolean active,
            String updatedBy
    ) {
        this.name = name.trim();
        this.description = normalizeOptional(description);
        this.sku = sku.trim().toUpperCase();
        this.barcode = normalizeOptional(barcode);
        this.category = category;
        this.brand = normalizeOptional(brand);
        this.unitOfMeasure = unitOfMeasure.trim().toUpperCase();
        this.productType = productType;
        if (active != null) {
            this.active = active;
        }
        this.updatedBy = updatedBy;
    }

    public void updateImageMetadata(
            String storageKey,
            String imageUrl,
            String contentType,
            String fileName,
            Long sizeBytes,
            String updatedBy
    ) {
        this.imageStorageKey = normalizeOptional(storageKey);
        this.imageUrl = normalizeOptional(imageUrl);
        this.imageContentType = normalizeOptional(contentType);
        this.imageFileName = normalizeOptional(fileName);
        this.imageSizeBytes = sizeBytes;
        this.updatedBy = updatedBy;
    }

    public void deactivate(String updatedBy) {
        this.active = false;
        this.updatedBy = updatedBy;
    }

    private static String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getSku() { return sku; }
    public String getBarcode() { return barcode; }
    public Category getCategory() { return category; }
    public String getBrand() { return brand; }
    public String getUnitOfMeasure() { return unitOfMeasure; }
    public ProductType getProductType() { return productType; }
    public String getImageStorageKey() { return imageStorageKey; }
    public String getImageUrl() { return imageUrl; }
    public String getImageContentType() { return imageContentType; }
    public String getImageFileName() { return imageFileName; }
    public Long getImageSizeBytes() { return imageSizeBytes; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public String getCreatedBy() { return createdBy; }
    public String getUpdatedBy() { return updatedBy; }
}
