package com.stockflow.inventory.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "stock_transfers")
public class StockTransfer {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @Column(name = "transfer_number", nullable = false, unique = true, length = 64)
    private String transferNumber;

    @Column(name = "source_warehouse_id", nullable = false, length = 36)
    private String sourceWarehouseId;

    @Column(name = "destination_warehouse_id", nullable = false, length = 36)
    private String destinationWarehouseId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private TransferStatus status = TransferStatus.DRAFT;

    @Column(length = 500)
    private String reason;

    @Column(name = "requested_by", length = 36)
    private String requestedBy;

    @Column(name = "approved_by", length = 36)
    private String approvedBy;

    @Column(name = "dispatched_at")
    private Instant dispatchedAt;

    @Column(name = "received_at")
    private Instant receivedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    private Long version;

    protected StockTransfer() {}

    public StockTransfer(String transferNumber, String sourceWarehouseId, String destinationWarehouseId,
                         String reason, String requestedBy) {
        this.id = UUID.randomUUID().toString();
        this.transferNumber = transferNumber;
        this.sourceWarehouseId = sourceWarehouseId.trim();
        this.destinationWarehouseId = destinationWarehouseId.trim();
        this.status = TransferStatus.DRAFT;
        this.reason = reason;
        this.requestedBy = requestedBy;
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

    public void setStatus(TransferStatus status) { this.status = status; }
    public void markApproved(String approverId) { this.status = TransferStatus.APPROVED; this.approvedBy = approverId; }
    public void markDispatched() { this.status = TransferStatus.IN_TRANSIT; this.dispatchedAt = Instant.now(); }
    public void markPartiallyReceived() { this.status = TransferStatus.PARTIALLY_RECEIVED; this.receivedAt = Instant.now(); }
    public void markCompleted() { this.status = TransferStatus.COMPLETED; this.receivedAt = Instant.now(); }

    public String getId() { return id; }
    public String getTransferNumber() { return transferNumber; }
    public String getSourceWarehouseId() { return sourceWarehouseId; }
    public String getDestinationWarehouseId() { return destinationWarehouseId; }
    public TransferStatus getStatus() { return status; }
    public String getReason() { return reason; }
    public String getRequestedBy() { return requestedBy; }
    public String getApprovedBy() { return approvedBy; }
    public Instant getDispatchedAt() { return dispatchedAt; }
    public Instant getReceivedAt() { return receivedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Long getVersion() { return version; }
}
