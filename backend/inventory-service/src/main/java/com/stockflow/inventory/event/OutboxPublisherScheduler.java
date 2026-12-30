package com.stockflow.inventory.event;

import com.stockflow.inventory.entity.InventoryOutboxEvent;
import com.stockflow.inventory.entity.OutboxStatus;
import com.stockflow.inventory.repository.InventoryOutboxEventRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

@Component
@ConditionalOnProperty(prefix = "stockflow.inventory.kafka", name = "enabled", havingValue = "true")
public class OutboxPublisherScheduler {
    private static final Logger log = LoggerFactory.getLogger(OutboxPublisherScheduler.class);
    private static final int MAX_RETRIES = 5;

    private final InventoryOutboxEventRepository outboxRepo;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final int batchSize;
    private final AtomicLong pendingGauge = new AtomicLong(0);
    private final AtomicLong failedGauge = new AtomicLong(0);
    private final Counter publishedCounter;
    private final Counter failedCounter;

    public OutboxPublisherScheduler(InventoryOutboxEventRepository outboxRepo,
                                    KafkaTemplate<String, String> kafkaTemplate,
                                    MeterRegistry meterRegistry,
                                    @Value("${stockflow.inventory.kafka.outbox-batch-size:50}") int batchSize) {
        this.outboxRepo = outboxRepo;
        this.kafkaTemplate = kafkaTemplate;
        this.batchSize = Math.max(1, batchSize);
        Gauge.builder("stockflow_outbox_pending_count", pendingGauge, AtomicLong::get)
                .tag("service", "inventory-service")
                .register(meterRegistry);
        Gauge.builder("stockflow_outbox_failed_count", failedGauge, AtomicLong::get)
                .tag("service", "inventory-service")
                .register(meterRegistry);
        this.publishedCounter = Counter.builder("stockflow_outbox_published_total")
                .tag("service", "inventory-service")
                .register(meterRegistry);
        this.failedCounter = Counter.builder("stockflow_outbox_publish_failures_total")
                .tag("service", "inventory-service")
                .register(meterRegistry);
    }

    @Scheduled(fixedDelayString = "${stockflow.inventory.kafka.outbox-poll-interval-ms:2000}")
    @Transactional
    public void publishPendingEvents() {
        List<InventoryOutboxEvent> ready = outboxRepo.findReadyToPublishSkipLocked(
                OutboxStatus.PENDING.name(), Instant.now(), batchSize
        );
        for (InventoryOutboxEvent event : ready) {
            try {
                kafkaTemplate.send(event.getTopic(), event.getEventKey(), event.getPayload())
                        .get(5, TimeUnit.SECONDS);
                event.markPublished();
                publishedCounter.increment();
                log.info("Published inventory outbox eventId={} type={} topic={}",
                        event.getEventId(), event.getEventType(), event.getTopic());
            } catch (Exception ex) {
                event.markFailed(ex.getMessage(), MAX_RETRIES);
                failedCounter.increment();
                log.warn("Failed to publish inventory outbox eventId={} retry={} error={}",
                        event.getEventId(), event.getRetryCount(), ex.getMessage());
            }
        }
        pendingGauge.set(outboxRepo.countByStatus(OutboxStatus.PENDING));
        failedGauge.set(outboxRepo.countByStatus(OutboxStatus.FAILED));
    }
}
