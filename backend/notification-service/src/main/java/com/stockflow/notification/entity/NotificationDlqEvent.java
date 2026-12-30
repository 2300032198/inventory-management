package com.stockflow.notification.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notification_dlq_events")
public class NotificationDlqEvent {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @Column(name = "event_id", length = 64, nullable = false, unique = true)
    private String eventId;

    @Column(length = 128, nullable = false)
    private String topic;

    @Column(name = "event_type", length = 64, nullable = false)
    private String eventType;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String payload;

    @Column(name = "failure_reason", length = 1000, nullable = false)
    private String failureReason;

    @Column(length = 24, nullable = false)
    private String status = "DEAD_LETTERED";

    @Column(name = "replay_count", nullable = false)
    private int replayCount = 0;

    @Column(name = "failed_at", nullable = false, updatable = false)
    private Instant failedAt;

    @Column(name = "last_replayed_at")
    private Instant lastReplayedAt;

    protected NotificationDlqEvent() {}

    public NotificationDlqEvent(String eventId, String topic, String eventType, String payload, String failureReason) {
        this.id = UUID.randomUUID().toString();
        this.eventId = eventId;
        this.topic = topic;
        this.eventType = eventType;
        this.payload = payload;
        this.failureReason = truncate(failureReason, 1000);
        this.status = "DEAD_LETTERED";
    }

    @PrePersist
    void onCreate() {
        if (this.id == null) this.id = UUID.randomUUID().toString();
        if (this.failedAt == null) this.failedAt = Instant.now();
    }

    public void recordReplaySucceeded() {
        this.replayCount += 1;
        this.status = "REPLAYED";
        this.lastReplayedAt = Instant.now();
    }

    public void recordReplayFailed(String error) {
        this.replayCount += 1;
        this.failureReason = truncate(error, 1000);
        this.status = "DEAD_LETTERED";
        this.lastReplayedAt = Instant.now();
    }

    public void recordReplayDuplicate() {
        this.replayCount += 1;
        this.status = "SKIPPED_DUPLICATE";
        this.lastReplayedAt = Instant.now();
    }

    private static String truncate(String val, int max) {
        if (val == null) return "Unknown error";
        return val.length() > max ? val.substring(0, max) : val;
    }

    public String getId() { return id; }
    public String getEventId() { return eventId; }
    public String getTopic() { return topic; }
    public String getEventType() { return eventType; }
    public String getPayload() { return payload; }
    public String getFailureReason() { return failureReason; }
    public String getStatus() { return status; }
    public int getReplayCount() { return replayCount; }
    public Instant getFailedAt() { return failedAt; }
    public Instant getLastReplayedAt() { return lastReplayedAt; }
}
