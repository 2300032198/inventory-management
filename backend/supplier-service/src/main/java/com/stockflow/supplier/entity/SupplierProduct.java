package com.stockflow.supplier.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "supplier_products")
public class SupplierProduct {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_id", nullable = false)
    private Supplier supplier;

    @Column(name = "product_id", nullable = false, length = 36)
    private String productId;

    @Column(name = "supplier_sku", length = 64)
    private String supplierSku;

    @Column(name = "supplier_product_name", length = 200)
    private String supplierProductName;

    @Column(name = "unit_price", nullable = false, precision = 19, scale = 4)
    private BigDecimal unitPrice;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "minimum_order_quantity", nullable = false)
    private int minimumOrderQuantity = 1;

    @Column(name = "lead_time_days")
    private Integer leadTimeDays;

    @Column(name = "preferred_supplier", nullable = false)
    private boolean preferredSupplier;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected SupplierProduct() {
    }

    public SupplierProduct(
            Supplier supplier,
            String productId,
            String supplierSku,
            String supplierProductName,
            BigDecimal unitPrice,
            String currency,
            int minimumOrderQuantity,
            Integer leadTimeDays,
            boolean preferredSupplier
    ) {
        this.id = UUID.randomUUID().toString();
        this.supplier = supplier;
        this.productId = productId.trim();
        this.supplierSku = normalize(supplierSku);
        this.supplierProductName = normalize(supplierProductName);
        this.unitPrice = unitPrice;
        this.currency = currency.trim().toUpperCase();
        this.minimumOrderQuantity = Math.max(1, minimumOrderQuantity);
        this.leadTimeDays = leadTimeDays;
        this.preferredSupplier = preferredSupplier;
        this.active = true;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (this.id == null) this.id = UUID.randomUUID().toString();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public void update(
            String supplierSku,
            String supplierProductName,
            BigDecimal unitPrice,
            String currency,
            int minimumOrderQuantity,
            Integer leadTimeDays,
            boolean preferredSupplier,
            Boolean active
    ) {
        this.supplierSku = normalize(supplierSku);
        this.supplierProductName = normalize(supplierProductName);
        this.unitPrice = unitPrice;
        this.currency = currency.trim().toUpperCase();
        this.minimumOrderQuantity = Math.max(1, minimumOrderQuantity);
        this.leadTimeDays = leadTimeDays;
        this.preferredSupplier = preferredSupplier;
        if (active != null) this.active = active;
    }

    public void setPreferredSupplier(boolean preferredSupplier) {
        this.preferredSupplier = preferredSupplier;
    }

    private static String normalize(String v) {
        return (v == null || v.isBlank()) ? null : v.trim();
    }

    public String getId() { return id; }
    public Supplier getSupplier() { return supplier; }
    public String getProductId() { return productId; }
    public String getSupplierSku() { return supplierSku; }
    public String getSupplierProductName() { return supplierProductName; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public String getCurrency() { return currency; }
    public int getMinimumOrderQuantity() { return minimumOrderQuantity; }
    public Integer getLeadTimeDays() { return leadTimeDays; }
    public boolean isPreferredSupplier() { return preferredSupplier; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
