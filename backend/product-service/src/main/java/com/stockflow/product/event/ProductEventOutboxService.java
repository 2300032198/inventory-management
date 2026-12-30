package com.stockflow.product.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockflow.product.config.ProductProperties;
import com.stockflow.product.domain.Category;
import com.stockflow.product.domain.OutboxEvent;
import com.stockflow.product.domain.Product;
import com.stockflow.product.repository.OutboxEventRepository;
import com.stockflow.product.security.CorrelationIdFilter;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Writes versioned lifecycle events to the transactional outbox table within
 * the caller's database transaction for at-least-once Kafka delivery.
 */
@Service
public class ProductEventOutboxService {

    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;
    private final String topic;

    public ProductEventOutboxService(
            OutboxEventRepository outboxEventRepository,
            ObjectMapper objectMapper,
            ProductProperties properties
    ) {
        this.outboxEventRepository = outboxEventRepository;
        this.objectMapper = objectMapper;
        this.topic = properties.kafka().topic();
    }

    public OutboxEvent enqueueProductEvent(String eventType, Product product) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", product.getId());
        data.put("sku", product.getSku());
        data.put("barcode", product.getBarcode());
        data.put("name", product.getName());
        data.put("categoryId", product.getCategory().getId());
        data.put("brand", product.getBrand());
        data.put("unitOfMeasure", product.getUnitOfMeasure());
        data.put("productType", product.getProductType().name());
        data.put("active", product.isActive());

        return saveOutbox(ProductEventEnvelope.AGGREGATE_PRODUCT, product.getId(), eventType, data);
    }

    public OutboxEvent enqueueCategoryEvent(String eventType, Category category) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", category.getId());
        data.put("name", category.getName());
        data.put("slug", category.getSlug());
        data.put("parentCategoryId", category.getParentCategory() == null ? null : category.getParentCategory().getId());
        data.put("active", category.isActive());

        return saveOutbox(ProductEventEnvelope.AGGREGATE_CATEGORY, category.getId(), eventType, data);
    }

    private OutboxEvent saveOutbox(
            String aggregateType,
            String aggregateId,
            String eventType,
            Map<String, Object> data
    ) {
        String eventId = UUID.randomUUID().toString();
        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        ProductEventEnvelope envelope = new ProductEventEnvelope(
                eventId,
                eventType,
                ProductEventEnvelope.CURRENT_VERSION,
                Instant.now(),
                correlationId,
                aggregateType,
                aggregateId,
                data
        );

        String payload;
        try {
            payload = objectMapper.writeValueAsString(envelope);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize product event payload", ex);
        }

        OutboxEvent event = new OutboxEvent(
                eventId,
                aggregateType,
                aggregateId,
                eventType,
                ProductEventEnvelope.CURRENT_VERSION,
                topic,
                aggregateId,
                payload,
                correlationId
        );
        return outboxEventRepository.save(event);
    }
}
