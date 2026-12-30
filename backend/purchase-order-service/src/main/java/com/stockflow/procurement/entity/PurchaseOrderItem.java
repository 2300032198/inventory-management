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
@Table(name = "purchase_order_items")
public class PurchaseOrderItem {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "purchase_order_id", nullable = false)
    private PurchaseOrder purchaseOrder;

    @Column(name = "product_id", nullable = false, length = 36)
    private String productId;

    @Column(name = "product_sku_snapshot", length = 64)
    private String productSkuSnapshot;

    @Column(name = "product_name_snapshot", length = 200)
    private String productNameSnapshot;

    @Column(name = "unit_of_measure", nullable = false, length = 32)
    private String unitOfMeasure = "EACH";

    @Column(name = "ordered_quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal orderedQuantity;

    @Column(name = "received_quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal receivedQuantity = PurchaseRequisition.scaleMoney(BigDecimal.ZERO);

    @Column(name = "unit_price", nullable = false, precision = 19, scale = 4)
    private BigDecimal unitPrice;

    @Column(name = "tax_rate", nullable = false, precision = 7, scale = 4)
    private BigDecimal taxRate = BigDecimal.ZERO;

    @Column(name = "line_discount", nullable = false, precision = 19, scale = 4)
    private BigDecimal lineDiscount = BigDecimal.ZERO;

    @Column(name = "line_total", nullable = false, precision = 19, scale = 4)
    private BigDecimal lineTotal = BigDecimal.ZERO;

    @Column(length = 500)
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected PurchaseOrderItem() {}

    public PurchaseOrderItem(PurchaseOrder purchaseOrder, String productId, String skuSnapshot, String nameSnapshot,
                             String unitOfMeasure, BigDecimal orderedQuantity, BigDecimal unitPrice,
                             BigDecimal taxRate, BigDecimal lineDiscount, String notes) {
        this.id = UUID.randomUUID().toString();
        this.purchaseOrder = purchaseOrder;
        this.productId = productId.trim();
        this.productSkuSnapshot = skuSnapshot;
        this.productNameSnapshot = nameSnapshot;
        this.unitOfMeasure = (unitOfMeasure == null || unitOfMeasure.isBlank()) ? "EACH" : unitOfMeasure.trim().toUpperCase();
        this.orderedQuantity = PurchaseRequisition.scaleMoney(orderedQuantity);
        this.receivedQuantity = PurchaseRequisition.scaleMoney(BigDecimal.ZERO);
        this.unitPrice = PurchaseRequisition.scaleMoney(unitPrice);
        this.taxRate = taxRate == null ? BigDecimal.ZERO : taxRate;
        this.lineDiscount = PurchaseRequisition.scaleMoney(lineDiscount);
        this.notes = notes;
        this.lineTotal = computeLineSubtotal().subtract(this.lineDiscount).add(computeLineTax());
        if (this.lineTotal.compareTo(BigDecimal.ZERO) < 0) {
            this.lineTotal = PurchaseRequisition.scaleMoney(BigDecimal.ZERO);
        }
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

    public BigDecimal computeLineSubtotal() {
        return PurchaseRequisition.scaleMoney(this.orderedQuantity.multiply(this.unitPrice));
    }

    public BigDecimal computeLineTax() {
        BigDecimal taxable = computeLineSubtotal().subtract(this.lineDiscount);
        if (taxable.compareTo(BigDecimal.ZERO) < 0) taxable = BigDecimal.ZERO;
        return PurchaseRequisition.scaleMoney(taxable.multiply(this.taxRate));
    }

    public BigDecimal getOutstandingQuantity() {
        BigDecimal diff = this.orderedQuantity.subtract(this.receivedQuantity);
        return PurchaseRequisition.scaleMoney(diff.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : diff);
    }

    public void addReceivedQuantity(BigDecimal qty) {
        this.receivedQuantity = PurchaseRequisition.scaleMoney(this.receivedQuantity.add(qty));
    }

    public String getId() { return id; }
    public PurchaseOrder getPurchaseOrder() { return purchaseOrder; }
    public String getProductId() { return productId; }
    public String getProductSkuSnapshot() { return productSkuSnapshot; }
    public String getProductNameSnapshot() { return productNameSnapshot; }
    public String getUnitOfMeasure() { return unitOfMeasure; }
    public BigDecimal getOrderedQuantity() { return orderedQuantity; }
    public BigDecimal getReceivedQuantity() { return receivedQuantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public BigDecimal getTaxRate() { return taxRate; }
    public BigDecimal getLineDiscount() { return lineDiscount; }
    public BigDecimal getLineTotal() { return lineTotal; }
    public String getNotes() { return notes; }
}
