package com.stockflow.procurement.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "goods_receiving_note_items")
public class GoodsReceivingNoteItem {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "grn_id", nullable = false)
    private GoodsReceivingNote grn;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "purchase_order_item_id", nullable = false)
    private PurchaseOrderItem purchaseOrderItem;

    @Column(name = "product_id", nullable = false, length = 36)
    private String productId;

    @Column(name = "destination_bin_id", nullable = false, length = 36)
    private String destinationBinId;

    @Column(name = "unit_of_measure", nullable = false, length = 32)
    private String unitOfMeasure;

    @Column(name = "received_quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal receivedQuantity;

    @Column(name = "accepted_quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal acceptedQuantity;

    @Column(name = "rejected_quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal rejectedQuantity;

    @Column(name = "damaged_quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal damagedQuantity;

    @Column(name = "batch_number", length = 64)
    private String batchNumber;

    @Column(name = "expiry_date")
    private LocalDate expiryDate;

    @Column(length = 500)
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected GoodsReceivingNoteItem() {}

    public GoodsReceivingNoteItem(GoodsReceivingNote grn, PurchaseOrderItem poItem, String destinationBinId,
                                  BigDecimal receivedQty, BigDecimal acceptedQty, BigDecimal rejectedQty,
                                  BigDecimal damagedQty, String batchNumber, LocalDate expiryDate, String notes) {
        this.id = UUID.randomUUID().toString();
        this.grn = grn;
        this.purchaseOrderItem = poItem;
        this.productId = poItem.getProductId();
        this.destinationBinId = destinationBinId.trim();
        this.unitOfMeasure = poItem.getUnitOfMeasure();
        this.receivedQuantity = PurchaseRequisition.scaleMoney(receivedQty);
        this.acceptedQuantity = PurchaseRequisition.scaleMoney(acceptedQty);
        this.rejectedQuantity = PurchaseRequisition.scaleMoney(rejectedQty);
        this.damagedQuantity = PurchaseRequisition.scaleMoney(damagedQty);
        this.batchNumber = batchNumber;
        this.expiryDate = expiryDate;
        this.notes = notes;
    }

    @PrePersist
    void onCreate() {
        if (this.id == null) this.id = UUID.randomUUID().toString();
        this.createdAt = Instant.now();
    }

    public String getId() { return id; }
    public GoodsReceivingNote getGrn() { return grn; }
    public PurchaseOrderItem getPurchaseOrderItem() { return purchaseOrderItem; }
    public String getProductId() { return productId; }
    public String getDestinationBinId() { return destinationBinId; }
    public String getUnitOfMeasure() { return unitOfMeasure; }
    public BigDecimal getReceivedQuantity() { return receivedQuantity; }
    public BigDecimal getAcceptedQuantity() { return acceptedQuantity; }
    public BigDecimal getRejectedQuantity() { return rejectedQuantity; }
    public BigDecimal getDamagedQuantity() { return damagedQuantity; }
    public String getBatchNumber() { return batchNumber; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public String getNotes() { return notes; }
}
