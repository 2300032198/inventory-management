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
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "goods_receiving_notes")
public class GoodsReceivingNote {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @Column(name = "grn_number", nullable = false, unique = true, length = 64)
    private String grnNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "purchase_order_id", nullable = false)
    private PurchaseOrder purchaseOrder;

    @Column(name = "warehouse_id", nullable = false, length = 36)
    private String warehouseId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private GrnStatus status = GrnStatus.DRAFT;

    @Column(name = "received_by", length = 36)
    private String receivedBy;

    @Column(name = "inspected_by", length = 36)
    private String inspectedBy;

    @Column(name = "received_at")
    private Instant receivedAt;

    @Column(name = "inspected_at")
    private Instant inspectedAt;

    @Column(length = 1000)
    private String notes;

    @Version
    private Long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected GoodsReceivingNote() {}

    public GoodsReceivingNote(String grnNumber, PurchaseOrder purchaseOrder, String warehouseId, String receivedBy, String notes) {
        this.id = UUID.randomUUID().toString();
        this.grnNumber = grnNumber;
        this.purchaseOrder = purchaseOrder;
        this.warehouseId = warehouseId;
        this.status = GrnStatus.DRAFT;
        this.receivedBy = receivedBy;
        this.receivedAt = Instant.now();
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

    public void setStatus(GrnStatus status) { this.status = status; }
    public void markInspected(GrnStatus decision, String inspectorId) {
        this.status = decision;
        this.inspectedBy = inspectorId;
        this.inspectedAt = Instant.now();
    }

    public String getId() { return id; }
    public String getGrnNumber() { return grnNumber; }
    public PurchaseOrder getPurchaseOrder() { return purchaseOrder; }
    public String getWarehouseId() { return warehouseId; }
    public GrnStatus getStatus() { return status; }
    public String getReceivedBy() { return receivedBy; }
    public String getInspectedBy() { return inspectedBy; }
    public Instant getReceivedAt() { return receivedAt; }
    public Instant getInspectedAt() { return inspectedAt; }
    public String getNotes() { return notes; }
    public Long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
