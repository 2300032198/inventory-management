package com.stockflow.inventory.event;

import java.time.Instant;
import java.util.Map;

public record InventoryEventEnvelope(
        String eventId,
        String eventType,
        int eventVersion,
        String aggregateId,
        Instant occurredAt,
        String correlationId,
        String actorId,
        Map<String, Object> payload
) {
    public static final int CURRENT_VERSION = 1;

    public static final String STOCK_RECEIVED = "StockReceived";
    public static final String STOCK_ISSUED = "StockIssued";
    public static final String STOCK_ADJUSTED = "StockAdjusted";
    public static final String STOCK_RESERVED = "StockReserved";
    public static final String STOCK_RESERVATION_RELEASED = "StockReservationReleased";
    public static final String STOCK_RESERVATION_CONSUMED = "StockReservationConsumed";
    public static final String STOCK_TRANSFER_REQUESTED = "StockTransferRequested";
    public static final String STOCK_TRANSFER_DISPATCHED = "StockTransferDispatched";
    public static final String STOCK_TRANSFER_RECEIVED = "StockTransferReceived";
    public static final String STOCK_TRANSFER_COMPLETED = "StockTransferCompleted";
    public static final String STOCK_LOW = "StockLow";
    public static final String STOCK_RECONCILED = "StockReconciled";
}
