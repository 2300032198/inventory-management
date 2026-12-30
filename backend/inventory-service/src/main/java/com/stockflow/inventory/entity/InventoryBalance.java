package com.stockflow.inventory.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "inventory_balances")
public class InventoryBalance {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @Column(name = "product_id", nullable = false, length = 36)
    private String productId;

    @Column(name = "warehouse_id", nullable = false, length = 36)
    private String warehouseId;

    @Column(name = "bin_id", nullable = false, length = 36)
    private String binId;

    @Column(name = "unit_of_measure", nullable = false, length = 32)
    private String unitOfMeasure;

    @Column(name = "on_hand_quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal onHandQuantity = BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);

    @Column(name = "reserved_quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal reservedQuantity = BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);

    @Version
    private Long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected InventoryBalance() {}

    public InventoryBalance(String productId, String warehouseId, String binId, String unitOfMeasure) {
        this.id = UUID.randomUUID().toString();
        this.productId = productId.trim();
        this.warehouseId = warehouseId.trim();
        this.binId = binId.trim();
        this.unitOfMeasure = unitOfMeasure.trim().toUpperCase();
        this.onHandQuantity = scale(BigDecimal.ZERO);
        this.reservedQuantity = scale(BigDecimal.ZERO);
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

    public BigDecimal getAvailableQuantity() {
        return scale(this.onHandQuantity.subtract(this.reservedQuantity));
    }

    public void increaseOnHand(BigDecimal qty) {
        this.onHandQuantity = scale(this.onHandQuantity.add(scale(qty)));
    }

    public void decreaseOnHand(BigDecimal qty) {
        BigDecimal next = scale(this.onHandQuantity.subtract(scale(qty)));
        if (next.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalStateException("On-hand quantity cannot become negative");
        }
        if (this.reservedQuantity.compareTo(next) > 0) {
            throw new IllegalStateException("On-hand quantity cannot fall below reserved quantity");
        }
        this.onHandQuantity = next;
    }

    public void reserve(BigDecimal qty) {
        BigDecimal amount = scale(qty);
        if (getAvailableQuantity().compareTo(amount) < 0) {
            throw new IllegalStateException("Insufficient available quantity to reserve");
        }
        this.reservedQuantity = scale(this.reservedQuantity.add(amount));
    }

    public void release(BigDecimal qty) {
        BigDecimal amount = scale(qty);
        BigDecimal next = scale(this.reservedQuantity.subtract(amount));
        if (next.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalStateException("Reserved quantity cannot become negative");
        }
        this.reservedQuantity = next;
    }

    public void consumeReserved(BigDecimal qty) {
        BigDecimal amount = scale(qty);
        if (this.reservedQuantity.compareTo(amount) < 0 || this.onHandQuantity.compareTo(amount) < 0) {
            throw new IllegalStateException("Insufficient reserved or on-hand quantity to consume");
        }
        this.reservedQuantity = scale(this.reservedQuantity.subtract(amount));
        this.onHandQuantity = scale(this.onHandQuantity.subtract(amount));
    }

    public static BigDecimal scale(BigDecimal val) {
        return val.setScale(4, RoundingMode.HALF_UP);
    }

    public String getId() { return id; }
    public String getProductId() { return productId; }
    public String getWarehouseId() { return warehouseId; }
    public String getBinId() { return binId; }
    public String getUnitOfMeasure() { return unitOfMeasure; }
    public BigDecimal getOnHandQuantity() { return onHandQuantity; }
    public BigDecimal getReservedQuantity() { return reservedQuantity; }
    public Long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
