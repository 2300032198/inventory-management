package com.stockflow.procurement.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "purchase_order_outbox_events")
public class PoOutboxEvent {

    @Id
    @Column(name = "event_id", length = 36, nullable = false, updatable = false)
    private String eventId;

    @Column(name = "aggregate_id", nullable = false, length = 36)
    private String aggregateId;

    @Column(name = "aggregate_version")
    private Long aggregateVersion;

    @Column(name = "event_type", nullable = false, length = 64)
    private String eventType;

    @Column(name = "event_version", nullable = false)
    private int eventVersion = 1;

    @Column(nullable = false, length = 128)
    private String topic;

    @Column(name = "event_key", nullable = false, length = 64)
    private String eventKey;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OutboxStatus status = OutboxStatus.PENDING;

    @Column(name = "retry_count", nullable = false)
    private int retryCount = 0;

    @Column(name = "next_attempt_at")
    private Instant nextAttemptAt;

    @Column(name = "correlation_id", length = 64)
    private String correlationId;

    @Column(name = "actor_id", length = 36)
    private String actorId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "last_error", length = 500)
    private String lastError;

    protected PoOutboxEvent() {}

    public PoOutboxEvent(String eventId, String aggregateId, Long aggregateVersion, String eventType,
                         int eventVersion, String topic, String eventKey, String payload,
                         String correlationId, String actorId) {
        this.eventId = eventId == null ? UUID.randomUUID().toString() : eventId;
        this.aggregateId = aggregateId;
        this.aggregateVersion = aggregateVersion;
        this.eventType = eventType;
        this.eventVersion = eventVersion;
        this.topic = topic;
        this.eventKey = eventKey;
        this.payload = payload;
        this.correlationId = correlationId;
        this.actorId = actorId;
        this.status = OutboxStatus.PENDING;
    }

    @PrePersist
    void onCreate() {
        if (this.eventId == null) this.eventId = UUID.randomUUID().toString();
        this.createdAt = Instant.now();
    }

    public void markPublished() {
        this.status = OutboxStatus.PUBLISHED;
        this.publishedAt = Instant.now();
        this.lastError = null;
    }

    public void markFailed(String error, int maxRetries) {
        this.retryCount += 1;
        this.lastError = error == null ? null : (error.length() > 500 ? error.substring(0, 500) : error);
        if (this.retryCount >= maxRetries) {
            this.status = OutboxStatus.FAILED;
        } else {
            this.nextAttemptAt = Instant.now().plusSeconds(Math.min(300L, 5L * (1L << Math.min(this.retryCount, 5))));
        }
    }

    public String getEventId() { return eventId; }
    public String getAggregateId() { return aggregateId; }
    public Long getAggregateVersion() { return aggregateVersion; }
    public String getEventType() { return eventType; }
    public int getEventVersion() { return eventVersion; }
    public String getTopic() { return topic; }
    public String getEventKey() { return eventKey; }
    public String getPayload() { return payload; }
    public OutboxStatus getStatus() { return status; }
    public int getRetryCount() { return retryCount; }
    public Instant getNextAttemptAt() { return nextAttemptAt; }
    public String getCorrelationId() { return correlationId; }
    public String getActorId() { return actorId; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getPublishedAt() { return publishedAt; }
    public String getLastError() { return lastError; }
}
