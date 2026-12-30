package com.stockflow.inventory.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Authoritative immutable stock movement ledger.
 * No setter methods or update workflows exist by design.
 */
@Entity
@Table(name = "stock_ledger")
public class StockLedgerEntry {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @Column(name = "movement_id", nullable = false, unique = true, length = 36, updatable = false)
    private String movementId;

    @Column(name = "product_id", nullable = false, length = 36, updatable = false)
    private String productId;

    @Column(name = "warehouse_id", nullable = false, length = 36, updatable = false)
    private String warehouseId;

    @Column(name = "bin_id", nullable = false, length = 36, updatable = false)
    private String binId;

    @Enumerated(EnumType.STRING)
    @Column(name = "movement_type", nullable = false, length = 40, updatable = false)
    private MovementType movementType;

    @Column(name = "quantity_delta", nullable = false, precision = 19, scale = 4, updatable = false)
    private BigDecimal quantityDelta;

    @Column(name = "quantity_before", nullable = false, precision = 19, scale = 4, updatable = false)
    private BigDecimal quantityBefore;

    @Column(name = "quantity_after", nullable = false, precision = 19, scale = 4, updatable = false)
    private BigDecimal quantityAfter;

    @Column(name = "unit_of_measure", nullable = false, length = 32, updatable = false)
    private String unitOfMeasure;

    @Column(name = "reference_type", length = 64, updatable = false)
    private String referenceType;

    @Column(name = "reference_id", length = 64, updatable = false)
    private String referenceId;

    @Column(name = "correlation_id", length = 64, updatable = false)
    private String correlationId;

    @Column(name = "idempotency_key", length = 128, updatable = false)
    private String idempotencyKey;

    @Column(name = "reason_code", length = 64, updatable = false)
    private String reasonCode;

    @Column(length = 1000, updatable = false)
    private String notes;

    @Column(name = "actor_id", length = 36, updatable = false)
    private String actorId;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected StockLedgerEntry() {}

    public StockLedgerEntry(
            String productId, String warehouseId, String binId, MovementType movementType,
            BigDecimal quantityDelta, BigDecimal quantityBefore, BigDecimal quantityAfter,
            String unitOfMeasure, String referenceType, String referenceId,
            String correlationId, String idempotencyKey, String reasonCode, String notes, String actorId
    ) {
        this.id = UUID.randomUUID().toString();
        this.movementId = UUID.randomUUID().toString();
        this.productId = productId;
        this.warehouseId = warehouseId;
        this.binId = binId;
        this.movementType = movementType;
        this.quantityDelta = InventoryBalance.scale(quantityDelta);
        this.quantityBefore = InventoryBalance.scale(quantityBefore);
        this.quantityAfter = InventoryBalance.scale(quantityAfter);
        this.unitOfMeasure = unitOfMeasure.trim().toUpperCase();
        this.referenceType = referenceType;
        this.referenceId = referenceId;
        this.correlationId = correlationId;
        this.idempotencyKey = idempotencyKey;
        this.reasonCode = reasonCode;
        this.notes = notes;
        this.actorId = actorId;
        this.occurredAt = Instant.now();
    }

    @PrePersist
    void onCreate() {
        if (this.id == null) this.id = UUID.randomUUID().toString();
        if (this.movementId == null) this.movementId = UUID.randomUUID().toString();
        if (this.occurredAt == null) this.occurredAt = Instant.now();
        this.createdAt = Instant.now();
    }

    public String getId() { return id; }
    public String getMovementId() { return movementId; }
    public String getProductId() { return productId; }
    public String getWarehouseId() { return warehouseId; }
    public String getBinId() { return binId; }
    public MovementType getMovementType() { return movementType; }
    public BigDecimal getQuantityDelta() { return quantityDelta; }
    public BigDecimal getQuantityBefore() { return quantityBefore; }
    public BigDecimal getQuantityAfter() { return quantityAfter; }
    public String getUnitOfMeasure() { return unitOfMeasure; }
    public String getReferenceType() { return referenceType; }
    public String getReferenceId() { return referenceId; }
    public String getCorrelationId() { return correlationId; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public String getReasonCode() { return reasonCode; }
    public String getNotes() { return notes; }
    public String getActorId() { return actorId; }
    public Instant getOccurredAt() { return occurredAt; }
    public Instant getCreatedAt() { return createdAt; }
}
