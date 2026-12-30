package com.stockflow.notification.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockflow.notification.service.DlqService;
import com.stockflow.notification.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "stockflow.notification.kafka.enabled", havingValue = "true")
public class NotificationKafkaConsumer {

    private static final Logger log = LoggerFactory.getLogger(NotificationKafkaConsumer.class);
    private final NotificationService notificationService;
    private final DlqService dlqService;
    private final ObjectMapper objectMapper;

    public NotificationKafkaConsumer(NotificationService notificationService,
                                     DlqService dlqService,
                                     ObjectMapper objectMapper) {
        this.notificationService = notificationService;
        this.dlqService = dlqService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "${stockflow.notification.kafka.procurement-topic:stockflow.procurement.events.v1}")
    public void onProcurementEvent(String message) {
        handleMessage("stockflow.procurement.events.v1", message);
    }

    @KafkaListener(topics = "${stockflow.notification.kafka.inventory-topic:stockflow.inventory.events.v1}")
    public void onInventoryEvent(String message) {
        handleMessage("stockflow.inventory.events.v1", message);
    }

    private void handleMessage(String topic, String message) {
        try {
            notificationService.processEvent(topic, message);
        } catch (Exception ex) {
            log.warn("Routing failed message from topic={} to DLQ: {}", topic, ex.getMessage());
            String eventId = null;
            String eventType = "UnknownEvent";
            try {
                JsonNode node = objectMapper.readTree(message);
                eventId = node.path("eventId").asText(null);
                eventType = node.path("eventType").asText("UnknownEvent");
            } catch (Exception ignored) {
                // Malformed JSON poison message; record with generated eventId
            }
            dlqService.recordFailure(eventId, topic, eventType, message, ex.getMessage());
        }
    }
}
