package com.stockflow.procurement.event;

import com.stockflow.procurement.config.ProcurementProperties;
import com.stockflow.procurement.entity.OutboxStatus;
import com.stockflow.procurement.entity.PoOutboxEvent;
import com.stockflow.procurement.repository.PoOutboxEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
public class OutboxPublisherScheduler {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisherScheduler.class);
    private static final int BATCH_SIZE = 50;
    private static final int MAX_RETRIES = 5;

    private final PoOutboxEventRepository outboxRepo;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ProcurementProperties properties;

    public OutboxPublisherScheduler(PoOutboxEventRepository outboxRepo,
                                    KafkaTemplate<String, String> kafkaTemplate,
                                    ProcurementProperties properties) {
        this.outboxRepo = outboxRepo;
        this.kafkaTemplate = kafkaTemplate;
        this.properties = properties;
    }

    @Scheduled(fixedDelayString = "${stockflow.procurement.kafka.outbox-poll-interval-ms:5000}")
    @Transactional
    public void publishPendingEvents() {
        if (properties.kafka() == null || !properties.kafka().enabled()) {
            return;
        }
        List<PoOutboxEvent> events = outboxRepo.findReadyToPublish(
                OutboxStatus.PENDING, Instant.now(), PageRequest.of(0, BATCH_SIZE)
        );
        for (PoOutboxEvent event : events) {
            try {
                kafkaTemplate.send(event.getTopic(), event.getEventKey(), event.getPayload())
                        .get(5, TimeUnit.SECONDS);
                event.markPublished();
            } catch (Exception ex) {
                log.warn("Failed to publish procurement outbox event id={} type={}: {}",
                        event.getEventId(), event.getEventType(), ex.getMessage());
                event.markFailed(ex.getMessage(), MAX_RETRIES);
            }
            outboxRepo.save(event);
        }
    }
}
