package com.stockflow.warehouse.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockflow.warehouse.config.WarehouseProperties;
import com.stockflow.warehouse.entity.OutboxEvent;
import com.stockflow.warehouse.repository.OutboxEventRepository;
import com.stockflow.warehouse.security.CorrelationIdFilter;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
public class WarehouseEventOutboxService {
    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;
    private final String topic;

    public WarehouseEventOutboxService(
            OutboxEventRepository outboxEventRepository,
            ObjectMapper objectMapper,
            WarehouseProperties properties
    ) {
        this.outboxEventRepository = outboxEventRepository;
        this.objectMapper = objectMapper;
        this.topic = properties.kafka().topic();
    }

    public OutboxEvent enqueue(String aggregateType, String aggregateId, String eventType, String actorId, Map<String, Object> data) {
        String eventId = UUID.randomUUID().toString();
        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        WarehouseEventEnvelope envelope = new WarehouseEventEnvelope(
                eventId, eventType, WarehouseEventEnvelope.CURRENT_VERSION,
                aggregateId, Instant.now(), correlationId, actorId, data
        );
        String json;
        try {
            json = objectMapper.writeValueAsString(envelope);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize warehouse event payload", ex);
        }
        return outboxEventRepository.save(new OutboxEvent(
                eventId, aggregateType, aggregateId, eventType,
                WarehouseEventEnvelope.CURRENT_VERSION, topic, aggregateId, json, correlationId, actorId
        ));
    }
}
