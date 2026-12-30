package com.stockflow.inventory.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockflow.inventory.config.InventoryProperties;
import com.stockflow.inventory.entity.InventoryOutboxEvent;
import com.stockflow.inventory.repository.InventoryOutboxEventRepository;
import com.stockflow.inventory.security.CorrelationIdFilter;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
public class InventoryEventOutboxService {
    private final InventoryOutboxEventRepository outboxRepo;
    private final ObjectMapper objectMapper;
    private final String topic;

    public InventoryEventOutboxService(
            InventoryOutboxEventRepository outboxRepo,
            ObjectMapper objectMapper,
            InventoryProperties properties
    ) {
        this.outboxRepo = outboxRepo;
        this.objectMapper = objectMapper;
        this.topic = properties.kafka().topic();
    }

    public InventoryOutboxEvent enqueue(String aggregateId, String eventType, String actorId, Map<String, Object> data) {
        String eventId = UUID.randomUUID().toString();
        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        InventoryEventEnvelope envelope = new InventoryEventEnvelope(
                eventId, eventType, InventoryEventEnvelope.CURRENT_VERSION,
                aggregateId, Instant.now(), correlationId, actorId, data
        );
        String json;
        try {
            json = objectMapper.writeValueAsString(envelope);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize inventory event payload", ex);
        }
        return outboxRepo.save(new InventoryOutboxEvent(
                eventId, aggregateId, eventType, InventoryEventEnvelope.CURRENT_VERSION,
                topic, aggregateId, json, correlationId, actorId
        ));
    }
}
