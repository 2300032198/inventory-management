package com.stockflow.notification.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockflow.notification.service.DlqService;
import com.stockflow.notification.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "stockflow.notification.kafka.enabled", havingValue = "true")
public class NotificationKafkaConsumer {

    private static final Logger log = LoggerFactory.getLogger(NotificationKafkaConsumer.class);

    private final NotificationService notificationService;
    private final DlqService dlqService;
    private final ObjectMapper objectMapper;
    private final int maxRetries;
    private final long retryBackoffMs;

    public NotificationKafkaConsumer(
            NotificationService notificationService,
            DlqService dlqService,
            ObjectMapper objectMapper,
            @Value("${stockflow.notification.kafka.max-retries:3}") int maxRetries,
            @Value("${stockflow.notification.kafka.retry-backoff-ms:200}") long retryBackoffMs) {
        this.notificationService = notificationService;
        this.dlqService = dlqService;
        this.objectMapper = objectMapper;
        this.maxRetries = Math.max(1, maxRetries);
        this.retryBackoffMs = Math.max(0L, retryBackoffMs);
    }

    @KafkaListener(
            topics = "${stockflow.notification.kafka.procurement-topic:stockflow.procurement.events.v1}",
            concurrency = "${stockflow.notification.kafka.procurement-concurrency:3}"
    )
    public void onProcurementEvent(
            String message,
            @Header(name = KafkaHeaders.RECEIVED_TOPIC, defaultValue = "stockflow.procurement.events.v1") String topic,
            @Header(name = KafkaHeaders.RECEIVED_PARTITION, defaultValue = "0") int partition,
            @Header(name = KafkaHeaders.OFFSET, defaultValue = "-1") long offset) {
        handleMessage(topic, partition, offset, message);
    }

    @KafkaListener(
            topics = "${stockflow.notification.kafka.inventory-topic:stockflow.inventory.events.v1}",
            concurrency = "${stockflow.notification.kafka.inventory-concurrency:6}"
    )
    public void onInventoryEvent(
            String message,
            @Header(name = KafkaHeaders.RECEIVED_TOPIC, defaultValue = "stockflow.inventory.events.v1") String topic,
            @Header(name = KafkaHeaders.RECEIVED_PARTITION, defaultValue = "0") int partition,
            @Header(name = KafkaHeaders.OFFSET, defaultValue = "-1") long offset) {
        handleMessage(topic, partition, offset, message);
    }

    void handleMessage(String topic, int partition, long offset, String message) {
        String eventId = null;
        String eventType = "UnknownEvent";
        try {
            JsonNode node = objectMapper.readTree(message);
            eventId = node.path("eventId").asText(null);
            eventType = node.path("eventType").asText("UnknownEvent");
        } catch (JsonProcessingException ex) {
            // Malformed JSON poison message: route directly to DLQ without wasting retries.
            log.warn("Malformed JSON poison message topic={} partition={} offset={} routed immediately to DLQ: {}",
                    topic, partition, offset, ex.getOriginalMessage());
            dlqService.recordFailure(null, topic, "MalformedJsonEvent", message, ex.getMessage());
            return;
        }

        Exception lastError = null;
        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            try {
                boolean processed = notificationService.processEvent(topic, message);
                log.debug("Kafka event processed={} topic={} partition={} offset={} eventId={} attempt={}",
                        processed, topic, partition, offset, eventId, attempt);
                return;
            } catch (Exception ex) {
                lastError = ex;
                log.warn("Failed processing topic={} partition={} offset={} eventId={} attempt={}/{}: {}",
                        topic, partition, offset, eventId, attempt, maxRetries, ex.getMessage());
                if (attempt < maxRetries && retryBackoffMs > 0) {
                    sleepBackoff(retryBackoffMs * attempt);
                }
            }
        }

        log.error("Retry budget exhausted; routing topic={} partition={} offset={} eventId={} eventType={} to DLQ",
                topic, partition, offset, eventId, eventType);
        dlqService.recordFailure(eventId, topic, eventType, message,
                lastError != null ? lastError.getMessage() : "Unknown processing failure");
    }

    private void sleepBackoff(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}
