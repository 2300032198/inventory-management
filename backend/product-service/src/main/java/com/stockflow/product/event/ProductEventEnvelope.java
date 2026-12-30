package com.stockflow.product.event;

import java.time.Instant;
import java.util.Map;

public record ProductEventEnvelope(
        String eventId,
        String eventType,
        int eventVersion,
        Instant occurredAt,
        String correlationId,
        String aggregateType,
        String aggregateId,
        Map<String, Object> data
) {
    public static final int CURRENT_VERSION = 1;
    public static final String AGGREGATE_PRODUCT = "PRODUCT";
    public static final String AGGREGATE_CATEGORY = "CATEGORY";

    public static final String PRODUCT_CREATED = "ProductCreated";
    public static final String PRODUCT_UPDATED = "ProductUpdated";
    public static final String PRODUCT_DEACTIVATED = "ProductDeactivated";
    public static final String CATEGORY_CREATED = "CategoryCreated";
    public static final String CATEGORY_UPDATED = "CategoryUpdated";
}
