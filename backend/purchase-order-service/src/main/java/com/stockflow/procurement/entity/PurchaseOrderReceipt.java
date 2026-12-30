package com.stockflow.procurement.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "purchase_order_receipts")
public class PurchaseOrderReceipt {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @Column(name = "grn_id", nullable = false, length = 36)
    private String grnId;

    @Column(name = "grn_item_id", nullable = false, length = 36)
    private String grnItemId;

    @Column(name = "purchase_order_id", nullable = false, length = 36)
    private String purchaseOrderId;

    @Column(name = "product_id", nullable = false, length = 36)
    private String productId;

    @Column(name = "warehouse_id", nullable = false, length = 36)
    private String warehouseId;

    @Column(name = "bin_id", nullable = false, length = 36)
    private String binId;

    @Column(name = "unit_of_measure", nullable = false, length = 32)
    private String unitOfMeasure;

    @Column(name = "accepted_quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal acceptedQuantity;

    @Column(name = "idempotency_key", nullable = false, unique = true, length = 128)
    private String idempotencyKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "integration_status", nullable = false, length = 32)
    private ReceiptIntegrationStatus integrationStatus = ReceiptIntegrationStatus.PENDING;

    @Column(name = "attempt_count", nullable = false)
    private int attemptCount = 0;

    @Column(name = "next_attempt_at")
    private Instant nextAttemptAt;

    @Column(name = "last_error", length = 1000)
    private String lastError;

    @Column(name = "inventory_balance_id", length = 36)
    private String inventoryBalanceId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    protected PurchaseOrderReceipt() {}

    public PurchaseOrderReceipt(String grnId, String grnItemId, String purchaseOrderId, String productId,
                                String warehouseId, String binId, String unitOfMeasure,
                                BigDecimal acceptedQuantity, String idempotencyKey) {
        this.id = UUID.randomUUID().toString();
        this.grnId = grnId;
        this.grnItemId = grnItemId;
        this.purchaseOrderId = purchaseOrderId;
        this.productId = productId;
        this.warehouseId = warehouseId;
        this.binId = binId;
        this.unitOfMeasure = unitOfMeasure;
        this.acceptedQuantity = PurchaseRequisition.scaleMoney(acceptedQuantity);
        this.idempotencyKey = idempotencyKey;
        this.integrationStatus = ReceiptIntegrationStatus.PENDING;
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

    public void markProcessing() {
        this.integrationStatus = ReceiptIntegrationStatus.PROCESSING;
        this.attemptCount += 1;
    }

    public void markSucceeded(String inventoryBalanceId) {
        this.integrationStatus = ReceiptIntegrationStatus.SUCCEEDED;
        this.inventoryBalanceId = inventoryBalanceId;
        this.lastError = null;
        this.completedAt = Instant.now();
    }

    public void markFailed(String error, int maxRetries) {
        this.lastError = error == null ? null : (error.length() > 1000 ? error.substring(0, 1000) : error);
        if (this.attemptCount >= maxRetries) {
            this.integrationStatus = ReceiptIntegrationStatus.FAILED;
        } else {
            this.integrationStatus = ReceiptIntegrationStatus.RETRY_PENDING;
            long backoffSeconds = Math.min(300L, 5L * (1L << Math.min(this.attemptCount, 5)));
            this.nextAttemptAt = Instant.now().plusSeconds(backoffSeconds);
        }
    }

    public String getId() { return id; }
    public String getGrnId() { return grnId; }
    public String getGrnItemId() { return grnItemId; }
    public String getPurchaseOrderId() { return purchaseOrderId; }
    public String getProductId() { return productId; }
    public String getWarehouseId() { return warehouseId; }
    public String getBinId() { return binId; }
    public String getUnitOfMeasure() { return unitOfMeasure; }
    public BigDecimal getAcceptedQuantity() { return acceptedQuantity; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public ReceiptIntegrationStatus getIntegrationStatus() { return integrationStatus; }
    public int getAttemptCount() { return attemptCount; }
    public Instant getNextAttemptAt() { return nextAttemptAt; }
    public String getLastError() { return lastError; }
    public String getInventoryBalanceId() { return inventoryBalanceId; }
    public Instant getCompletedAt() { return completedAt; }
}
