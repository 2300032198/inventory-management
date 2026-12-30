package com.stockflow.supplier.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockflow.supplier.config.SupplierProperties;
import com.stockflow.supplier.entity.OutboxEvent;
import com.stockflow.supplier.entity.Supplier;
import com.stockflow.supplier.entity.SupplierProduct;
import com.stockflow.supplier.repository.OutboxEventRepository;
import com.stockflow.supplier.security.CorrelationIdFilter;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class SupplierEventOutboxService {

    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;
    private final String topic;

    public SupplierEventOutboxService(
            OutboxEventRepository outboxEventRepository,
            ObjectMapper objectMapper,
            SupplierProperties properties
    ) {
        this.outboxEventRepository = outboxEventRepository;
        this.objectMapper = objectMapper;
        this.topic = properties.kafka().topic();
    }

    public OutboxEvent enqueueSupplierEvent(String eventType, Supplier supplier, String actorId) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", supplier.getId());
        payload.put("supplierCode", supplier.getSupplierCode());
        payload.put("displayName", supplier.getDisplayName());
        payload.put("status", supplier.getStatus().name());
        payload.put("currency", supplier.getCurrency());
        payload.put("leadTimeDays", supplier.getLeadTimeDays());
        return save(supplier.getId(), eventType, actorId, payload);
    }

    public OutboxEvent enqueueSupplierProductEvent(String eventType, SupplierProduct sp, String actorId) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", sp.getId());
        payload.put("supplierId", sp.getSupplier().getId());
        payload.put("productId", sp.getProductId());
        payload.put("supplierSku", sp.getSupplierSku());
        payload.put("unitPrice", sp.getUnitPrice());
        payload.put("currency", sp.getCurrency());
        payload.put("preferredSupplier", sp.isPreferredSupplier());
        payload.put("active", sp.isActive());
        return save(sp.getSupplier().getId(), eventType, actorId, payload);
    }

    private OutboxEvent save(String aggregateId, String eventType, String actorId, Map<String, Object> data) {
        String eventId = UUID.randomUUID().toString();
        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        SupplierEventEnvelope envelope = new SupplierEventEnvelope(
                eventId, eventType, SupplierEventEnvelope.CURRENT_VERSION,
                aggregateId, Instant.now(), correlationId, actorId, data
        );
        String json;
        try {
            json = objectMapper.writeValueAsString(envelope);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize supplier event payload", ex);
        }
        return outboxEventRepository.save(new OutboxEvent(
                eventId, SupplierEventEnvelope.AGGREGATE_SUPPLIER, aggregateId, eventType,
                SupplierEventEnvelope.CURRENT_VERSION, topic, aggregateId, json, correlationId, actorId
        ));
    }
}
