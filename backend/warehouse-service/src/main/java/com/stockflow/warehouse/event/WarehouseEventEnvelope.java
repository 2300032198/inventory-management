package com.stockflow.warehouse.event;

import java.time.Instant;
import java.util.Map;

public record WarehouseEventEnvelope(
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
    public static final String AGGREGATE_WAREHOUSE = "WAREHOUSE";
    public static final String AGGREGATE_LOCATION = "LOCATION";

    public static final String WAREHOUSE_CREATED = "WarehouseCreated";
    public static final String WAREHOUSE_UPDATED = "WarehouseUpdated";
    public static final String WAREHOUSE_STATUS_CHANGED = "WarehouseStatusChanged";
    public static final String ZONE_CREATED = "ZoneCreated";
    public static final String AISLE_CREATED = "AisleCreated";
    public static final String RACK_CREATED = "RackCreated";
    public static final String SHELF_CREATED = "ShelfCreated";
    public static final String BIN_CREATED = "BinCreated";
    public static final String LOCATION_STATUS_CHANGED = "LocationStatusChanged";
}
