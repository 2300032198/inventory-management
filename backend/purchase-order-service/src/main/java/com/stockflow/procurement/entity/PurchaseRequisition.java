package com.stockflow.procurement.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
@Table(name = "purchase_requisitions")
public class PurchaseRequisition {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @Column(name = "requisition_number", nullable = false, unique = true, length = 64)
    private String requisitionNumber;

    @Column(name = "requester_id", nullable = false, length = 36)
    private String requesterId;

    @Column(name = "warehouse_id", length = 36)
    private String warehouseId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private RequisitionStatus status = RequisitionStatus.DRAFT;

    @Column(nullable = false, length = 3)
    private String currency = "USD";

    @Column(name = "estimated_total", nullable = false, precision = 19, scale = 4)
    private BigDecimal estimatedTotal = scaleMoney(BigDecimal.ZERO);

    @Column(length = 1000)
    private String notes;

    @Version
    private Long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "created_by", length = 36)
    private String createdBy;

    @Column(name = "updated_by", length = 36)
    private String updatedBy;

    protected PurchaseRequisition() {}

    public PurchaseRequisition(String requisitionNumber, String requesterId, String warehouseId, String currency, String notes) {
        this.id = UUID.randomUUID().toString();
        this.requisitionNumber = requisitionNumber;
        this.requesterId = requesterId;
        this.warehouseId = warehouseId;
        this.currency = (currency == null || currency.isBlank()) ? "USD" : currency.trim().toUpperCase();
        this.notes = notes;
        this.status = RequisitionStatus.DRAFT;
        this.estimatedTotal = scaleMoney(BigDecimal.ZERO);
        this.createdBy = requesterId;
        this.updatedBy = requesterId;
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

    public void updateEstimatedTotal(BigDecimal total, String actorId) {
        this.estimatedTotal = scaleMoney(total);
        this.updatedBy = actorId;
    }

    public void setStatus(RequisitionStatus status, String actorId) {
        this.status = status;
        this.updatedBy = actorId;
    }

    public static BigDecimal scaleMoney(BigDecimal val) {
        return (val == null ? BigDecimal.ZERO : val).setScale(4, RoundingMode.HALF_UP);
    }

    public String getId() { return id; }
    public String getRequisitionNumber() { return requisitionNumber; }
    public String getRequesterId() { return requesterId; }
    public String getWarehouseId() { return warehouseId; }
    public RequisitionStatus getStatus() { return status; }
    public String getCurrency() { return currency; }
    public BigDecimal getEstimatedTotal() { return estimatedTotal; }
    public String getNotes() { return notes; }
    public Long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public String getCreatedBy() { return createdBy; }
    public String getUpdatedBy() { return updatedBy; }
}
