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
@Table(name = "stock_transfer_items")
public class StockTransferItem {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "transfer_id", nullable = false)
    private StockTransfer transfer;

    @Column(name = "product_id", nullable = false, length = 36)
    private String productId;

    @Column(name = "source_bin_id", nullable = false, length = 36)
    private String sourceBinId;

    @Column(name = "destination_bin_id", nullable = false, length = 36)
    private String destinationBinId;

    @Column(name = "requested_quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal requestedQuantity;

    @Column(name = "dispatched_quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal dispatchedQuantity;

    @Column(name = "received_quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal receivedQuantity;

    @Column(name = "unit_of_measure", nullable = false, length = 32)
    private String unitOfMeasure;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected StockTransferItem() {}

    public StockTransferItem(StockTransfer transfer, String productId, String sourceBinId, String destinationBinId,
                             BigDecimal requestedQuantity, String unitOfMeasure) {
        this.id = UUID.randomUUID().toString();
        this.transfer = transfer;
        this.productId = productId.trim();
        this.sourceBinId = sourceBinId.trim();
        this.destinationBinId = destinationBinId.trim();
        this.requestedQuantity = InventoryBalance.scale(requestedQuantity);
        this.dispatchedQuantity = InventoryBalance.scale(BigDecimal.ZERO);
        this.receivedQuantity = InventoryBalance.scale(BigDecimal.ZERO);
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

    public void markDispatched(BigDecimal qty) {
        this.dispatchedQuantity = InventoryBalance.scale(qty);
    }

    public BigDecimal getInTransitQuantity() {
        return InventoryBalance.scale(this.dispatchedQuantity.subtract(this.receivedQuantity));
    }

    public void addReceived(BigDecimal qty) {
        BigDecimal amount = InventoryBalance.scale(qty);
        if (amount.compareTo(getInTransitQuantity()) > 0) {
            throw new IllegalStateException("Cannot receive more than dispatched in-transit quantity");
        }
        this.receivedQuantity = InventoryBalance.scale(this.receivedQuantity.add(amount));
    }

    public String getId() { return id; }
    public StockTransfer getTransfer() { return transfer; }
    public String getProductId() { return productId; }
    public String getSourceBinId() { return sourceBinId; }
    public String getDestinationBinId() { return destinationBinId; }
    public BigDecimal getRequestedQuantity() { return requestedQuantity; }
    public BigDecimal getDispatchedQuantity() { return dispatchedQuantity; }
    public BigDecimal getReceivedQuantity() { return receivedQuantity; }
    public String getUnitOfMeasure() { return unitOfMeasure; }
}
