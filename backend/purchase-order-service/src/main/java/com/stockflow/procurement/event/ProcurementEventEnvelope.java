package com.stockflow.procurement.event;

import java.time.Instant;
import java.util.Map;

public record ProcurementEventEnvelope(
        String eventId,
        String eventType,
        int eventVersion,
        String aggregateId,
        Long aggregateVersion,
        Instant occurredAt,
        String correlationId,
        String actorId,
        String source,
        Map<String, Object> payload
) {}
