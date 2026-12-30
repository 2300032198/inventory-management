package com.stockflow.inventory.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "inventory_policies")
public class InventoryPolicy {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @Column(name = "product_id", nullable = false, length = 36)
    private String productId;

    @Column(name = "warehouse_id", nullable = false, length = 36)
    private String warehouseId;

    @Column(name = "bin_id", length = 36)
    private String binId;

    @Column(name = "minimum_quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal minimumQuantity;

    @Column(name = "reorder_point", nullable = false, precision = 19, scale = 4)
    private BigDecimal reorderPoint;

    @Column(name = "safety_stock", nullable = false, precision = 19, scale = 4)
    private BigDecimal safetyStock;

    @Column(name = "maximum_quantity", precision = 19, scale = 4)
    private BigDecimal maximumQuantity;

    @Column(name = "low_stock_alert_active", nullable = false)
    private boolean lowStockAlertActive = false;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected InventoryPolicy() {}

    public InventoryPolicy(String productId, String warehouseId, String binId,
                           BigDecimal minimumQuantity, BigDecimal reorderPoint,
                           BigDecimal safetyStock, BigDecimal maximumQuantity) {
        this.id = UUID.randomUUID().toString();
        this.productId = productId.trim();
        this.warehouseId = warehouseId.trim();
        this.binId = binId == null || binId.isBlank() ? null : binId.trim();
        this.minimumQuantity = InventoryBalance.scale(minimumQuantity);
        this.reorderPoint = InventoryBalance.scale(reorderPoint);
        this.safetyStock = InventoryBalance.scale(safetyStock);
        this.maximumQuantity = maximumQuantity == null ? null : InventoryBalance.scale(maximumQuantity);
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
    void onUpdate() { this.updatedAt = Instant.now(); }

    public void update(BigDecimal min, BigDecimal reorder, BigDecimal safety, BigDecimal max, Boolean active) {
        this.minimumQuantity = InventoryBalance.scale(min);
        this.reorderPoint = InventoryBalance.scale(reorder);
        this.safetyStock = InventoryBalance.scale(safety);
        this.maximumQuantity = max == null ? null : InventoryBalance.scale(max);
        if (active != null) this.active = active;
    }

    public void setLowStockAlertActive(boolean active) { this.lowStockAlertActive = active; }

    public String getId() { return id; }
    public String getProductId() { return productId; }
    public String getWarehouseId() { return warehouseId; }
    public String getBinId() { return binId; }
    public BigDecimal getMinimumQuantity() { return minimumQuantity; }
    public BigDecimal getReorderPoint() { return reorderPoint; }
    public BigDecimal getSafetyStock() { return safetyStock; }
    public BigDecimal getMaximumQuantity() { return maximumQuantity; }
    public boolean isLowStockAlertActive() { return lowStockAlertActive; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
