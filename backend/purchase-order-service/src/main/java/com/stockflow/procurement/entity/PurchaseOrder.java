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
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "purchase_orders")
public class PurchaseOrder {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @Column(name = "po_number", nullable = false, unique = true, length = 64)
    private String poNumber;

    @Column(name = "requisition_id", length = 36)
    private String requisitionId;

    @Column(name = "supplier_id", nullable = false, length = 36)
    private String supplierId;

    @Column(name = "supplier_name_snapshot", length = 200)
    private String supplierNameSnapshot;

    @Column(name = "delivery_warehouse_id", nullable = false, length = 36)
    private String deliveryWarehouseId;

    @Column(name = "warehouse_name_snapshot", length = 200)
    private String warehouseNameSnapshot;

    @Column(name = "order_date", nullable = false)
    private LocalDate orderDate;

    @Column(name = "expected_delivery_date")
    private LocalDate expectedDeliveryDate;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "subtotal_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal subtotalAmount = PurchaseRequisition.scaleMoney(BigDecimal.ZERO);

    @Column(name = "tax_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal taxAmount = PurchaseRequisition.scaleMoney(BigDecimal.ZERO);

    @Column(name = "discount_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal discountAmount = PurchaseRequisition.scaleMoney(BigDecimal.ZERO);

    @Column(name = "total_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal totalAmount = PurchaseRequisition.scaleMoney(BigDecimal.ZERO);

    @Column(name = "payment_terms", length = 100)
    private String paymentTerms;

    @Column(name = "delivery_instructions", length = 1000)
    private String deliveryInstructions;

    @Column(length = 2000)
    private String notes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private PurchaseOrderStatus status = PurchaseOrderStatus.DRAFT;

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

    protected PurchaseOrder() {}

    public PurchaseOrder(String poNumber, String requisitionId, String supplierId, String supplierNameSnapshot,
                         String deliveryWarehouseId, String warehouseNameSnapshot,
                         LocalDate orderDate, LocalDate expectedDeliveryDate, String currency,
                         String paymentTerms, String deliveryInstructions, String notes, String createdBy) {
        this.id = UUID.randomUUID().toString();
        this.poNumber = poNumber;
        this.requisitionId = requisitionId;
        this.supplierId = supplierId.trim();
        this.supplierNameSnapshot = supplierNameSnapshot;
        this.deliveryWarehouseId = deliveryWarehouseId.trim();
        this.warehouseNameSnapshot = warehouseNameSnapshot;
        this.orderDate = orderDate == null ? LocalDate.now() : orderDate;
        this.expectedDeliveryDate = expectedDeliveryDate;
        this.currency = (currency == null || currency.isBlank()) ? "USD" : currency.trim().toUpperCase();
        this.paymentTerms = paymentTerms;
        this.deliveryInstructions = deliveryInstructions;
        this.notes = notes;
        this.status = PurchaseOrderStatus.DRAFT;
        this.createdBy = createdBy;
        this.updatedBy = createdBy;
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

    public void updateDraft(LocalDate expectedDeliveryDate, String currency, String paymentTerms,
                            String deliveryInstructions, String notes, String actorId) {
        this.expectedDeliveryDate = expectedDeliveryDate;
        if (currency != null && !currency.isBlank()) this.currency = currency.trim().toUpperCase();
        this.paymentTerms = paymentTerms;
        this.deliveryInstructions = deliveryInstructions;
        this.notes = notes;
        this.updatedBy = actorId;
    }

    public void applyTotals(BigDecimal subtotal, BigDecimal tax, BigDecimal discount, BigDecimal total) {
        this.subtotalAmount = PurchaseRequisition.scaleMoney(subtotal);
        this.taxAmount = PurchaseRequisition.scaleMoney(tax);
        this.discountAmount = PurchaseRequisition.scaleMoney(discount);
        this.totalAmount = PurchaseRequisition.scaleMoney(total);
    }

    public void setStatus(PurchaseOrderStatus status, String actorId) {
        this.status = status;
        this.updatedBy = actorId;
    }

    public String getId() { return id; }
    public String getPoNumber() { return poNumber; }
    public String getRequisitionId() { return requisitionId; }
    public String getSupplierId() { return supplierId; }
    public String getSupplierNameSnapshot() { return supplierNameSnapshot; }
    public String getDeliveryWarehouseId() { return deliveryWarehouseId; }
    public String getWarehouseNameSnapshot() { return warehouseNameSnapshot; }
    public LocalDate getOrderDate() { return orderDate; }
    public LocalDate getExpectedDeliveryDate() { return expectedDeliveryDate; }
    public String getCurrency() { return currency; }
    public BigDecimal getSubtotalAmount() { return subtotalAmount; }
    public BigDecimal getTaxAmount() { return taxAmount; }
    public BigDecimal getDiscountAmount() { return discountAmount; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public String getPaymentTerms() { return paymentTerms; }
    public String getDeliveryInstructions() { return deliveryInstructions; }
    public String getNotes() { return notes; }
    public PurchaseOrderStatus getStatus() { return status; }
    public Long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public String getCreatedBy() { return createdBy; }
    public String getUpdatedBy() { return updatedBy; }
}
