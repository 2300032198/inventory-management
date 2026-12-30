package com.stockflow.inventory.event;

import com.stockflow.inventory.entity.InventoryOutboxEvent;
import com.stockflow.inventory.entity.OutboxStatus;
import com.stockflow.inventory.repository.InventoryOutboxEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
@ConditionalOnProperty(prefix = "stockflow.inventory.kafka", name = "enabled", havingValue = "true")
public class OutboxPublisherScheduler {
    private static final Logger log = LoggerFactory.getLogger(OutboxPublisherScheduler.class);
    private static final int BATCH_SIZE = 50;
    private static final int MAX_RETRIES = 5;

    private final InventoryOutboxEventRepository outboxRepo;
    private final KafkaTemplate<String, String> kafkaTemplate;

    public OutboxPublisherScheduler(InventoryOutboxEventRepository outboxRepo, KafkaTemplate<String, String> kafkaTemplate) {
        this.outboxRepo = outboxRepo;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Scheduled(fixedDelayString = "${stockflow.inventory.kafka.outbox-poll-interval-ms:5000}")
    @Transactional
    public void publishPendingEvents() {
        List<InventoryOutboxEvent> ready = outboxRepo.findReadyToPublish(
                OutboxStatus.PENDING, Instant.now(), PageRequest.of(0, BATCH_SIZE)
        );
        for (InventoryOutboxEvent event : ready) {
            try {
                kafkaTemplate.send(event.getTopic(), event.getEventKey(), event.getPayload())
                        .get(5, TimeUnit.SECONDS);
                event.markPublished();
                log.info("Published inventory outbox eventId={} type={} topic={}",
                        event.getEventId(), event.getEventType(), event.getTopic());
            } catch (Exception ex) {
                event.markFailed(ex.getMessage(), MAX_RETRIES);
                log.warn("Failed to publish inventory outbox eventId={} retry={} error={}",
                        event.getEventId(), event.getRetryCount(), ex.getMessage());
            }
        }
    }
}
