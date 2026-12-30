package com.stockflow.notification.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notification_dlq_replay_history")
public class NotificationDlqReplayHistory {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @Column(name = "dlq_record_id", length = 36, nullable = false)
    private String dlqRecordId;

    @Column(name = "event_id", length = 64, nullable = false)
    private String eventId;

    @Column(name = "replayed_by", length = 36, nullable = false)
    private String replayedBy;

    @Column(length = 24, nullable = false)
    private String outcome;

    @Column(name = "error_message", length = 1000)
    private String errorMessage;

    @Column(name = "replayed_at", nullable = false, updatable = false)
    private Instant replayedAt;

    protected NotificationDlqReplayHistory() {}

    public NotificationDlqReplayHistory(String dlqRecordId, String eventId, String replayedBy, String outcome, String errorMessage) {
        this.id = UUID.randomUUID().toString();
        this.dlqRecordId = dlqRecordId;
        this.eventId = eventId;
        this.replayedBy = replayedBy;
        this.outcome = outcome;
        this.errorMessage = errorMessage == null ? null : (errorMessage.length() > 1000 ? errorMessage.substring(0, 1000) : errorMessage);
    }

    @PrePersist
    void onCreate() {
        if (this.id == null) this.id = UUID.randomUUID().toString();
        this.replayedAt = Instant.now();
    }

    public String getId() { return id; }
    public String getDlqRecordId() { return dlqRecordId; }
    public String getEventId() { return eventId; }
    public String getReplayedBy() { return replayedBy; }
    public String getOutcome() { return outcome; }
    public String getErrorMessage() { return errorMessage; }
    public Instant getReplayedAt() { return replayedAt; }
}
