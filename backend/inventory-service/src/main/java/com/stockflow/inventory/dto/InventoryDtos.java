package com.stockflow.inventory.dto;

import com.stockflow.inventory.entity.MovementType;
import com.stockflow.inventory.entity.ReservationStatus;
import com.stockflow.inventory.entity.TransferStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class InventoryDtos {

    private InventoryDtos() {}

    public record StockBalanceResponse(
            String id, String productId, String warehouseId, String binId, String unitOfMeasure,
            BigDecimal onHandQuantity, BigDecimal reservedQuantity, BigDecimal availableQuantity,
            Long version, Instant updatedAt
    ) {}

    public record StockReceiptRequest(
            @NotBlank String productId,
            @NotBlank String warehouseId,
            @NotBlank String binId,
            @NotNull @DecimalMin(value = "0.0001") BigDecimal quantity,
            @NotBlank @Size(max = 32) String unitOfMeasure,
            String referenceType,
            String referenceId,
            String reasonCode,
            String notes,
            boolean openingBalance
    ) {}

    public record StockIssueRequest(
            @NotBlank String productId,
            @NotBlank String warehouseId,
            @NotBlank String binId,
            @NotNull @DecimalMin(value = "0.0001") BigDecimal quantity,
            @NotBlank @Size(max = 32) String unitOfMeasure,
            String referenceType,
            String referenceId,
            String reasonCode,
            String notes
    ) {}

    public record StockAdjustmentRequest(
            @NotBlank String productId,
            @NotBlank String warehouseId,
            @NotBlank String binId,
            @NotNull BigDecimal quantityDelta,
            @NotBlank @Size(max = 32) String unitOfMeasure,
            @NotBlank String reasonCode,
            String notes
    ) {}

    public record StockLedgerResponse(
            String id, String movementId, String productId, String warehouseId, String binId,
            MovementType movementType, BigDecimal quantityDelta, BigDecimal quantityBefore,
            BigDecimal quantityAfter, String unitOfMeasure, String referenceType, String referenceId,
            String correlationId, String idempotencyKey, String reasonCode, String notes,
            String actorId, Instant occurredAt
    ) {}

    public record ReservationItemRequest(
            @NotBlank String productId,
            @NotBlank String warehouseId,
            @NotBlank String binId,
            @NotNull @DecimalMin(value = "0.0001") BigDecimal quantity,
            @NotBlank String unitOfMeasure
    ) {}

    public record CreateReservationRequest(
            @NotBlank String referenceType,
            @NotBlank String referenceId,
            Instant expiresAt,
            @NotEmpty @Valid List<ReservationItemRequest> items
    ) {}

    public record ReservationActionItem(
            @NotBlank String reservationItemId,
            @NotNull @DecimalMin(value = "0.0001") BigDecimal quantity
    ) {}

    public record ReservationActionRequest(
            List<@Valid ReservationActionItem> items,
            String reasonCode,
            String notes
    ) {}

    public record ReservationItemResponse(
            String id, String productId, String warehouseId, String binId,
            BigDecimal requestedQuantity, BigDecimal reservedQuantity,
            BigDecimal consumedQuantity, BigDecimal releasedQuantity,
            BigDecimal remainingQuantity, String unitOfMeasure
    ) {}

    public record ReservationResponse(
            String id, String reservationNumber, String referenceType, String referenceId,
            ReservationStatus status, Instant expiresAt, String createdBy,
            Instant createdAt, Instant updatedAt, List<ReservationItemResponse> items
    ) {}

    public record TransferItemRequest(
            @NotBlank String productId,
            @NotBlank String sourceBinId,
            @NotBlank String destinationBinId,
            @NotNull @DecimalMin(value = "0.0001") BigDecimal quantity,
            @NotBlank String unitOfMeasure
    ) {}

    public record CreateTransferRequest(
            @NotBlank String sourceWarehouseId,
            @NotBlank String destinationWarehouseId,
            String reason,
            @NotEmpty @Valid List<TransferItemRequest> items
    ) {}

    public record TransferReceiptLine(
            @NotBlank String transferItemId,
            @NotNull @DecimalMin(value = "0.0001") BigDecimal receivedQuantity
    ) {}

    public record ReceiveTransferRequest(
            @NotEmpty @Valid List<TransferReceiptLine> items,
            String notes
    ) {}

    public record TransferItemResponse(
            String id, String productId, String sourceBinId, String destinationBinId,
            BigDecimal requestedQuantity, BigDecimal dispatchedQuantity,
            BigDecimal receivedQuantity, BigDecimal inTransitQuantity, String unitOfMeasure
    ) {}

    public record TransferResponse(
            String id, String transferNumber, String sourceWarehouseId, String destinationWarehouseId,
            TransferStatus status, String reason, String requestedBy, String approvedBy,
            Instant dispatchedAt, Instant receivedAt, Instant createdAt, Instant updatedAt,
            List<TransferItemResponse> items
    ) {}

    public record PolicyRequest(
            @NotBlank String productId,
            @NotBlank String warehouseId,
            String binId,
            @NotNull @DecimalMin("0.0") BigDecimal minimumQuantity,
            @NotNull @DecimalMin("0.0") BigDecimal reorderPoint,
            @NotNull @DecimalMin("0.0") BigDecimal safetyStock,
            BigDecimal maximumQuantity,
            Boolean active
    ) {}

    public record PolicyResponse(
            String id, String productId, String warehouseId, String binId,
            BigDecimal minimumQuantity, BigDecimal reorderPoint, BigDecimal safetyStock,
            BigDecimal maximumQuantity, boolean lowStockAlertActive, boolean active,
            Instant createdAt, Instant updatedAt
    ) {}

    public record ReconciliationRequest(
            @NotBlank String scope,
            String scopeId
    ) {}

    public record ReconciliationResponse(
            String id, String scope, String scopeId, String status, int mismatchCount,
            String detailsJson, String initiatedBy, Instant startedAt, Instant completedAt
    ) {}
}
