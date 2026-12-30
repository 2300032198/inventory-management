package com.stockflow.product.event;

import com.stockflow.product.domain.OutboxEvent;
import com.stockflow.product.domain.OutboxStatus;
import com.stockflow.product.repository.OutboxEventRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OutboxPublisherSchedulerTest {

    @Test
    @SuppressWarnings("unchecked")
    void publishesPendingEventAndMarksPublished() {
        OutboxEventRepository repo = mock(OutboxEventRepository.class);
        KafkaTemplate<String, String> kafka = mock(KafkaTemplate.class);
        OutboxPublisherScheduler scheduler = new OutboxPublisherScheduler(repo, kafka);

        OutboxEvent event = new OutboxEvent(
                "evt-1", "PRODUCT", "prod-1", "ProductCreated", 1,
                "stockflow.product.events.v1", "prod-1", "{\"eventId\":\"evt-1\"}", "corr-1"
        );
        when(repo.findByStatusOrderByCreatedAtAsc(eq(OutboxStatus.PENDING), any(Pageable.class)))
                .thenReturn(List.of(event));
        when(kafka.send("stockflow.product.events.v1", "prod-1", "{\"eventId\":\"evt-1\"}"))
                .thenReturn(CompletableFuture.completedFuture(mock(SendResult.class)));

        scheduler.publishPendingEvents();

        verify(kafka).send("stockflow.product.events.v1", "prod-1", "{\"eventId\":\"evt-1\"}");
        assertThat(event.getStatus()).isEqualTo(OutboxStatus.PUBLISHED);
        assertThat(event.getPublishedAt()).isNotNull();
    }

    @Test
    @SuppressWarnings("unchecked")
    void recordsFailureAndRetriesWhenKafkaSendFails() {
        OutboxEventRepository repo = mock(OutboxEventRepository.class);
        KafkaTemplate<String, String> kafka = mock(KafkaTemplate.class);
        OutboxPublisherScheduler scheduler = new OutboxPublisherScheduler(repo, kafka);

        OutboxEvent event = new OutboxEvent(
                "evt-2", "PRODUCT", "prod-2", "ProductUpdated", 1,
                "stockflow.product.events.v1", "prod-2", "{}", "corr-2"
        );
        when(repo.findByStatusOrderByCreatedAtAsc(eq(OutboxStatus.PENDING), any(Pageable.class)))
                .thenReturn(List.of(event));
        when(kafka.send(any(), any(), any()))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException("Broker unavailable")));

        scheduler.publishPendingEvents();

        assertThat(event.getStatus()).isEqualTo(OutboxStatus.PENDING);
        assertThat(event.getRetryCount()).isEqualTo(1);
        assertThat(event.getLastError()).contains("Broker unavailable");
    }
}
