package com.stockflow.notification.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notification_preferences")
public class NotificationPreference {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @Column(name = "user_id", nullable = false, length = 36)
    private String userId;

    @Column(name = "event_type", nullable = false, length = 64)
    private String eventType;

    @Column(name = "in_app_enabled", nullable = false)
    private boolean inAppEnabled = true;

    @Column(name = "email_enabled", nullable = false)
    private boolean emailEnabled = false;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected NotificationPreference() {}

    public NotificationPreference(String userId, String eventType, boolean inAppEnabled, boolean emailEnabled) {
        this.id = UUID.randomUUID().toString();
        this.userId = userId;
        this.eventType = eventType;
        this.inAppEnabled = inAppEnabled;
        this.emailEnabled = emailEnabled;
    }

    @PrePersist
    @PreUpdate
    void touch() {
        if (this.id == null) this.id = UUID.randomUUID().toString();
        this.updatedAt = Instant.now();
    }

    public void update(boolean inAppEnabled, boolean emailEnabled) {
        this.inAppEnabled = inAppEnabled;
        this.emailEnabled = emailEnabled;
    }

    public String getId() { return id; }
    public String getUserId() { return userId; }
    public String getEventType() { return eventType; }
    public boolean isInAppEnabled() { return inAppEnabled; }
    public boolean isEmailEnabled() { return emailEnabled; }
    public Instant getUpdatedAt() { return updatedAt; }
}
