package com.stockflow.procurement.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockflow.procurement.config.ProcurementProperties;
import com.stockflow.procurement.entity.PoOutboxEvent;
import com.stockflow.procurement.repository.PoOutboxEventRepository;
import com.stockflow.procurement.security.CorrelationIdFilter;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
public class ProcurementOutboxService {

    private static final String SOURCE = "purchase-order-service";
    private final PoOutboxEventRepository outboxRepo;
    private final ObjectMapper objectMapper;
    private final ProcurementProperties properties;

    public ProcurementOutboxService(PoOutboxEventRepository outboxRepo,
                                    ObjectMapper objectMapper,
                                    ProcurementProperties properties) {
        this.outboxRepo = outboxRepo;
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    public PoOutboxEvent enqueue(String aggregateId, Long aggregateVersion, String eventType,
                                 String actorId, Map<String, Object> payload) {
        String eventId = UUID.randomUUID().toString();
        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        ProcurementEventEnvelope envelope = new ProcurementEventEnvelope(
                eventId,
                eventType,
                1,
                aggregateId,
                aggregateVersion,
                Instant.now(),
                correlationId,
                actorId,
                SOURCE,
                payload == null ? Map.of() : payload
        );
        String json;
        try {
            json = objectMapper.writeValueAsString(envelope);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize procurement outbox event", e);
        }
        String topic = properties.kafka() != null && properties.kafka().topic() != null
                ? properties.kafka().topic()
                : "stockflow.procurement.events.v1";
        PoOutboxEvent event = new PoOutboxEvent(
                eventId, aggregateId, aggregateVersion, eventType, 1,
                topic, aggregateId, json, correlationId, actorId
        );
        return outboxRepo.save(event);
    }
}
