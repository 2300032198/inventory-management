package com.stockflow.inventory.entity;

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
@Table(name = "inventory_reservation_items")
public class InventoryReservationItem {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reservation_id", nullable = false)
    private InventoryReservation reservation;

    @Column(name = "product_id", nullable = false, length = 36)
    private String productId;

    @Column(name = "warehouse_id", nullable = false, length = 36)
    private String warehouseId;

    @Column(name = "bin_id", nullable = false, length = 36)
    private String binId;

    @Column(name = "requested_quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal requestedQuantity;

    @Column(name = "reserved_quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal reservedQuantity;

    @Column(name = "consumed_quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal consumedQuantity;

    @Column(name = "released_quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal releasedQuantity;

    @Column(name = "unit_of_measure", nullable = false, length = 32)
    private String unitOfMeasure;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected InventoryReservationItem() {}

    public InventoryReservationItem(InventoryReservation reservation, String productId, String warehouseId,
                                    String binId, BigDecimal requestedQuantity, String unitOfMeasure) {
        this.id = UUID.randomUUID().toString();
        this.reservation = reservation;
        this.productId = productId.trim();
        this.warehouseId = warehouseId.trim();
        this.binId = binId.trim();
        BigDecimal qty = InventoryBalance.scale(requestedQuantity);
        this.requestedQuantity = qty;
        this.reservedQuantity = qty;
        this.consumedQuantity = InventoryBalance.scale(BigDecimal.ZERO);
        this.releasedQuantity = InventoryBalance.scale(BigDecimal.ZERO);
        this.unitOfMeasure = unitOfMeasure.trim().toUpperCase();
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

    public BigDecimal getRemainingQuantity() {
        return InventoryBalance.scale(reservedQuantity.subtract(consumedQuantity).subtract(releasedQuantity));
    }

    public void addConsumed(BigDecimal qty) {
        BigDecimal amount = InventoryBalance.scale(qty);
        if (amount.compareTo(getRemainingQuantity()) > 0) {
            throw new IllegalStateException("Cannot consume more than remaining reserved quantity");
        }
        this.consumedQuantity = InventoryBalance.scale(this.consumedQuantity.add(amount));
    }

    public void addReleased(BigDecimal qty) {
        BigDecimal amount = InventoryBalance.scale(qty);
        if (amount.compareTo(getRemainingQuantity()) > 0) {
            throw new IllegalStateException("Cannot release more than remaining reserved quantity");
        }
        this.releasedQuantity = InventoryBalance.scale(this.releasedQuantity.add(amount));
    }

    public String getId() { return id; }
    public InventoryReservation getReservation() { return reservation; }
    public String getProductId() { return productId; }
    public String getWarehouseId() { return warehouseId; }
    public String getBinId() { return binId; }
    public BigDecimal getRequestedQuantity() { return requestedQuantity; }
    public BigDecimal getReservedQuantity() { return reservedQuantity; }
    public BigDecimal getConsumedQuantity() { return consumedQuantity; }
    public BigDecimal getReleasedQuantity() { return releasedQuantity; }
    public String getUnitOfMeasure() { return unitOfMeasure; }
}
