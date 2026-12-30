package com.stockflow.notification.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "notification_consumer_inbox")
public class NotificationConsumerInbox {

    @Id
    @Column(name = "event_id", length = 64, nullable = false, updatable = false)
    private String eventId;

    @Column(nullable = false, length = 128)
    private String topic;

    @Column(name = "event_type", nullable = false, length = 64)
    private String eventType;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "error_message", length = 500)
    private String errorMessage;

    @Column(name = "received_at", nullable = false, updatable = false)
    private Instant receivedAt;

    @Column(name = "processed_at")
    private Instant processedAt;

    protected NotificationConsumerInbox() {}

    public NotificationConsumerInbox(String eventId, String topic, String eventType, String status) {
        this.eventId = eventId;
        this.topic = topic;
        this.eventType = eventType;
        this.status = status;
    }

    @PrePersist
    void onCreate() {
        this.receivedAt = Instant.now();
    }

    public void markProcessed() {
        this.status = "PROCESSED";
        this.processedAt = Instant.now();
    }

    public void markFailed(String error) {
        this.status = "FAILED";
        this.errorMessage = error == null ? null : (error.length() > 500 ? error.substring(0, 500) : error);
        this.processedAt = Instant.now();
    }

    public String getEventId() { return eventId; }
    public String getTopic() { return topic; }
    public String getEventType() { return eventType; }
    public String getStatus() { return status; }
}
