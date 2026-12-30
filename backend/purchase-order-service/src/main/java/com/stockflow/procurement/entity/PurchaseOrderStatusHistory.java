package com.stockflow.procurement.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "purchase_order_status_history")
public class PurchaseOrderStatusHistory {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "purchase_order_id", nullable = false)
    private PurchaseOrder purchaseOrder;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", length = 32)
    private PurchaseOrderStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", nullable = false, length = 32)
    private PurchaseOrderStatus toStatus;

    @Column(name = "changed_by", length = 36)
    private String changedBy;

    @Column(length = 1000)
    private String reason;

    @Column(name = "correlation_id", length = 64)
    private String correlationId;

    @Column(name = "changed_at", nullable = false, updatable = false)
    private Instant changedAt;

    protected PurchaseOrderStatusHistory() {}

    public PurchaseOrderStatusHistory(PurchaseOrder po, PurchaseOrderStatus fromStatus,
                                      PurchaseOrderStatus toStatus, String changedBy,
                                      String reason, String correlationId) {
        this.id = UUID.randomUUID().toString();
        this.purchaseOrder = po;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.changedBy = changedBy;
        this.reason = reason;
        this.correlationId = correlationId;
        this.changedAt = Instant.now();
    }

    @PrePersist
    void onCreate() {
        if (this.id == null) this.id = UUID.randomUUID().toString();
        if (this.changedAt == null) this.changedAt = Instant.now();
    }

    public String getId() { return id; }
    public PurchaseOrderStatus getFromStatus() { return fromStatus; }
    public PurchaseOrderStatus getToStatus() { return toStatus; }
    public String getChangedBy() { return changedBy; }
    public String getReason() { return reason; }
    public String getCorrelationId() { return correlationId; }
    public Instant getChangedAt() { return changedAt; }
}
