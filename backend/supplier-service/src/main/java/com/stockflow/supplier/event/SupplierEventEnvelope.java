package com.stockflow.supplier.event;

import java.time.Instant;
import java.util.Map;

public record SupplierEventEnvelope(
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
    public static final String AGGREGATE_SUPPLIER = "SUPPLIER";

    public static final String SUPPLIER_CREATED = "SupplierCreated";
    public static final String SUPPLIER_UPDATED = "SupplierUpdated";
    public static final String SUPPLIER_ACTIVATED = "SupplierActivated";
    public static final String SUPPLIER_SUSPENDED = "SupplierSuspended";
    public static final String SUPPLIER_DEACTIVATED = "SupplierDeactivated";
    public static final String SUPPLIER_PRODUCT_LINKED = "SupplierProductLinked";
    public static final String SUPPLIER_PRODUCT_UPDATED = "SupplierProductUpdated";
}
