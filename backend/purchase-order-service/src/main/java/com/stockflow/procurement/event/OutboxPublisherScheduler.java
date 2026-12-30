package com.stockflow.procurement.event;

import com.stockflow.procurement.config.ProcurementProperties;
import com.stockflow.procurement.entity.OutboxStatus;
import com.stockflow.procurement.entity.PoOutboxEvent;
import com.stockflow.procurement.repository.PoOutboxEventRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

@Component
public class OutboxPublisherScheduler {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisherScheduler.class);
    private static final int MAX_RETRIES = 5;

    private final PoOutboxEventRepository outboxRepo;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ProcurementProperties properties;
    private final int batchSize;
    private final AtomicLong pendingGauge = new AtomicLong(0);
    private final AtomicLong failedGauge = new AtomicLong(0);
    private final Counter publishedCounter;
    private final Counter failedCounter;

    public OutboxPublisherScheduler(PoOutboxEventRepository outboxRepo,
                                    KafkaTemplate<String, String> kafkaTemplate,
                                    ProcurementProperties properties,
                                    MeterRegistry meterRegistry,
                                    @Value("${stockflow.procurement.kafka.outbox-batch-size:50}") int batchSize) {
        this.outboxRepo = outboxRepo;
        this.kafkaTemplate = kafkaTemplate;
        this.properties = properties;
        this.batchSize = Math.max(1, batchSize);
        Gauge.builder("stockflow_outbox_pending_count", pendingGauge, AtomicLong::get)
                .tag("service", "purchase-order-service")
                .register(meterRegistry);
        Gauge.builder("stockflow_outbox_failed_count", failedGauge, AtomicLong::get)
                .tag("service", "purchase-order-service")
                .register(meterRegistry);
        this.publishedCounter = Counter.builder("stockflow_outbox_published_total")
                .tag("service", "purchase-order-service")
                .register(meterRegistry);
        this.failedCounter = Counter.builder("stockflow_outbox_publish_failures_total")
                .tag("service", "purchase-order-service")
                .register(meterRegistry);
    }

    @Scheduled(fixedDelayString = "${stockflow.procurement.kafka.outbox-poll-interval-ms:2000}")
    @Transactional
    public void publishPendingEvents() {
        if (properties.kafka() == null || !properties.kafka().enabled()) {
            return;
        }
        List<PoOutboxEvent> events = outboxRepo.findReadyToPublishSkipLocked(
                OutboxStatus.PENDING.name(), Instant.now(), batchSize
        );
        for (PoOutboxEvent event : events) {
            try {
                kafkaTemplate.send(event.getTopic(), event.getEventKey(), event.getPayload())
                        .get(5, TimeUnit.SECONDS);
                event.markPublished();
                publishedCounter.increment();
            } catch (Exception ex) {
                log.warn("Failed to publish procurement outbox event id={} type={}: {}",
                        event.getEventId(), event.getEventType(), ex.getMessage());
                event.markFailed(ex.getMessage(), MAX_RETRIES);
                failedCounter.increment();
            }
            outboxRepo.save(event);
        }
        pendingGauge.set(outboxRepo.countByStatus(OutboxStatus.PENDING));
        failedGauge.set(outboxRepo.countByStatus(OutboxStatus.FAILED));
    }
}
