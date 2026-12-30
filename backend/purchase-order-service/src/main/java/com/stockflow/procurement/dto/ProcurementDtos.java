package com.stockflow.procurement.dto;

import com.stockflow.procurement.entity.ApprovalDecision;
import com.stockflow.procurement.entity.GrnStatus;
import com.stockflow.procurement.entity.PurchaseOrderStatus;
import com.stockflow.procurement.entity.ReceiptIntegrationStatus;
import com.stockflow.procurement.entity.RequisitionStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class ProcurementDtos {

    private ProcurementDtos() {}

    // ── Requisition DTOs ──────────────────────────────────────────────────────
    public record RequisitionItemRequest(
            @NotBlank String productId,
            String supplierId,
            String unitOfMeasure,
            @NotNull @DecimalMin(value = "0.0001") BigDecimal requestedQuantity,
            @NotNull @DecimalMin(value = "0.0000") BigDecimal estimatedUnitPrice,
            @Size(max = 500) String notes
    ) {}

    public record CreateRequisitionRequest(
            String warehouseId,
            @Size(max = 3) String currency,
            @Size(max = 1000) String notes,
            @NotEmpty @Valid List<RequisitionItemRequest> items
    ) {}

    public record RequisitionItemResponse(
            String id,
            String productId,
            String supplierId,
            String unitOfMeasure,
            BigDecimal requestedQuantity,
            BigDecimal estimatedUnitPrice,
            BigDecimal lineEstimate,
            String notes
    ) {}

    public record RequisitionResponse(
            String id,
            String requisitionNumber,
            String requesterId,
            String warehouseId,
            RequisitionStatus status,
            String currency,
            BigDecimal estimatedTotal,
            String notes,
            Long version,
            Instant createdAt,
            Instant updatedAt,
            List<RequisitionItemResponse> items
    ) {}

    // ── Purchase Order DTOs ───────────────────────────────────────────────────
    public record PurchaseOrderItemRequest(
            @NotBlank String productId,
            String unitOfMeasure,
            @NotNull @DecimalMin(value = "0.0001") BigDecimal orderedQuantity,
            @NotNull @DecimalMin(value = "0.0000") BigDecimal unitPrice,
            @DecimalMin(value = "0.0000") BigDecimal taxRate,
            @DecimalMin(value = "0.0000") BigDecimal lineDiscount,
            @Size(max = 500) String notes
    ) {}

    public record CreatePurchaseOrderRequest(
            String requisitionId,
            @NotBlank String supplierId,
            @NotBlank String deliveryWarehouseId,
            LocalDate orderDate,
            LocalDate expectedDeliveryDate,
            @Size(max = 3) String currency,
            @Size(max = 100) String paymentTerms,
            @Size(max = 1000) String deliveryInstructions,
            @Size(max = 2000) String notes,
            @NotEmpty @Valid List<PurchaseOrderItemRequest> items
    ) {}

    public record UpdatePurchaseOrderRequest(
            LocalDate expectedDeliveryDate,
            @Size(max = 3) String currency,
            @Size(max = 100) String paymentTerms,
            @Size(max = 1000) String deliveryInstructions,
            @Size(max = 2000) String notes,
            @Valid List<PurchaseOrderItemRequest> items
    ) {}

    public record ApprovalActionRequest(
            @Size(max = 1000) String comments,
            Long expectedVersion
    ) {}

    public record CancelOrderRequest(
            @Size(max = 1000) String reason
    ) {}

    public record PurchaseOrderItemResponse(
            String id,
            String productId,
            String productSkuSnapshot,
            String productNameSnapshot,
            String unitOfMeasure,
            BigDecimal orderedQuantity,
            BigDecimal receivedQuantity,
            BigDecimal outstandingQuantity,
            BigDecimal unitPrice,
            BigDecimal taxRate,
            BigDecimal lineDiscount,
            BigDecimal lineTotal,
            String notes
    ) {}

    public record ApprovalResponse(
            String id,
            String approverId,
            ApprovalDecision decision,
            String comments,
            int approvalSequence,
            long poVersion,
            Instant decidedAt
    ) {}

    public record StatusHistoryResponse(
            String id,
            PurchaseOrderStatus fromStatus,
            PurchaseOrderStatus toStatus,
            String changedBy,
            String reason,
            String correlationId,
            Instant changedAt
    ) {}

    public record PurchaseOrderResponse(
            String id,
            String poNumber,
            String requisitionId,
            String supplierId,
            String supplierNameSnapshot,
            String deliveryWarehouseId,
            String warehouseNameSnapshot,
            LocalDate orderDate,
            LocalDate expectedDeliveryDate,
            String currency,
            BigDecimal subtotalAmount,
            BigDecimal taxAmount,
            BigDecimal discountAmount,
            BigDecimal totalAmount,
            String paymentTerms,
            String deliveryInstructions,
            String notes,
            PurchaseOrderStatus status,
            Long version,
            Instant createdAt,
            Instant updatedAt,
            String createdBy,
            String updatedBy,
            List<PurchaseOrderItemResponse> items,
            List<ApprovalResponse> approvals,
            List<StatusHistoryResponse> statusHistory
    ) {}

    // ── GRN DTOs ──────────────────────────────────────────────────────────────
    public record GrnItemRequest(
            @NotBlank String purchaseOrderItemId,
            @NotBlank String destinationBinId,
            @NotNull @DecimalMin(value = "0.0001") BigDecimal receivedQuantity,
            @NotNull @DecimalMin(value = "0.0000") BigDecimal acceptedQuantity,
            @DecimalMin(value = "0.0000") BigDecimal rejectedQuantity,
            @DecimalMin(value = "0.0000") BigDecimal damagedQuantity,
            @Size(max = 64) String batchNumber,
            LocalDate expiryDate,
            @Size(max = 500) String notes
    ) {}

    public record CreateGrnRequest(
            @NotBlank String purchaseOrderId,
            @Size(max = 1000) String notes,
            @NotEmpty @Valid List<GrnItemRequest> items
    ) {}

    public record GrnDecisionRequest(
            @Size(max = 1000) String notes
    ) {}

    public record GrnItemResponse(
            String id,
            String purchaseOrderItemId,
            String productId,
            String destinationBinId,
            String unitOfMeasure,
            BigDecimal receivedQuantity,
            BigDecimal acceptedQuantity,
            BigDecimal rejectedQuantity,
            BigDecimal damagedQuantity,
            String batchNumber,
            LocalDate expiryDate,
            String notes
    ) {}

    public record ReceiptIntegrationResponse(
            String id,
            String grnItemId,
            String productId,
            String warehouseId,
            String binId,
            String unitOfMeasure,
            BigDecimal acceptedQuantity,
            String idempotencyKey,
            ReceiptIntegrationStatus integrationStatus,
            int attemptCount,
            Instant nextAttemptAt,
            String lastError,
            String inventoryBalanceId,
            Instant completedAt
    ) {}

    public record GrnResponse(
            String id,
            String grnNumber,
            String purchaseOrderId,
            String poNumber,
            String warehouseId,
            GrnStatus status,
            String receivedBy,
            String inspectedBy,
            Instant receivedAt,
            Instant inspectedAt,
            String notes,
            Long version,
            Instant createdAt,
            Instant updatedAt,
            List<GrnItemResponse> items,
            List<ReceiptIntegrationResponse> receipts
    ) {}

    // ── Summary / Analytics DTO ───────────────────────────────────────────────
    public record ProcurementSummaryResponse(
            long draftPurchaseOrders,
            long pendingApprovalPurchaseOrders,
            long approvedPurchaseOrders,
            long partiallyReceivedPurchaseOrders,
            long fullyReceivedPurchaseOrders,
            long closedPurchaseOrders,
            long cancelledPurchaseOrders,
            long draftGrns,
            long acceptedGrns,
            long pendingReceiptIntegrations,
            long failedReceiptIntegrations,
            long pendingOutboxEvents
    ) {}
}
