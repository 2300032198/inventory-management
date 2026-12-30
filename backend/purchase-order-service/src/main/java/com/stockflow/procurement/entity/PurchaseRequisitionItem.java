package com.stockflow.procurement.entity;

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
@Table(name = "purchase_requisition_items")
public class PurchaseRequisitionItem {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requisition_id", nullable = false)
    private PurchaseRequisition requisition;

    @Column(name = "product_id", nullable = false, length = 36)
    private String productId;

    @Column(name = "supplier_id", length = 36)
    private String supplierId;

    @Column(name = "unit_of_measure", nullable = false, length = 32)
    private String unitOfMeasure = "EACH";

    @Column(name = "requested_quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal requestedQuantity;

    @Column(name = "estimated_unit_price", nullable = false, precision = 19, scale = 4)
    private BigDecimal estimatedUnitPrice;

    @Column(length = 500)
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected PurchaseRequisitionItem() {}

    public PurchaseRequisitionItem(PurchaseRequisition requisition, String productId, String supplierId,
                                   String unitOfMeasure, BigDecimal requestedQuantity,
                                   BigDecimal estimatedUnitPrice, String notes) {
        this.id = UUID.randomUUID().toString();
        this.requisition = requisition;
        this.productId = productId.trim();
        this.supplierId = (supplierId == null || supplierId.isBlank()) ? null : supplierId.trim();
        this.unitOfMeasure = (unitOfMeasure == null || unitOfMeasure.isBlank()) ? "EACH" : unitOfMeasure.trim().toUpperCase();
        this.requestedQuantity = PurchaseRequisition.scaleMoney(requestedQuantity);
        this.estimatedUnitPrice = PurchaseRequisition.scaleMoney(estimatedUnitPrice);
        this.notes = notes;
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

    public void update(String supplierId, String unitOfMeasure, BigDecimal qty, BigDecimal price, String notes) {
        this.supplierId = (supplierId == null || supplierId.isBlank()) ? null : supplierId.trim();
        this.unitOfMeasure = (unitOfMeasure == null || unitOfMeasure.isBlank()) ? this.unitOfMeasure : unitOfMeasure.trim().toUpperCase();
        this.requestedQuantity = PurchaseRequisition.scaleMoney(qty);
        this.estimatedUnitPrice = PurchaseRequisition.scaleMoney(price);
        this.notes = notes;
    }

    public BigDecimal getLineEstimate() {
        return PurchaseRequisition.scaleMoney(this.requestedQuantity.multiply(this.estimatedUnitPrice));
    }

    public String getId() { return id; }
    public PurchaseRequisition getRequisition() { return requisition; }
    public String getProductId() { return productId; }
    public String getSupplierId() { return supplierId; }
    public String getUnitOfMeasure() { return unitOfMeasure; }
    public BigDecimal getRequestedQuantity() { return requestedQuantity; }
    public BigDecimal getEstimatedUnitPrice() { return estimatedUnitPrice; }
    public String getNotes() { return notes; }
}
