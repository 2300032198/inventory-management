package com.stockflow.notification.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "notification_templates")
public class NotificationTemplate {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @Column(name = "event_type", nullable = false, length = 64)
    private String eventType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NotificationChannel channel;

    @Column(name = "title_template", nullable = false, length = 200)
    private String titleTemplate;

    @Column(name = "body_template", nullable = false, length = 1000)
    private String bodyTemplate;

    @Enumerated(EnumType.STRING)
    @Column(name = "default_severity", nullable = false, length = 20)
    private NotificationSeverity defaultSeverity;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected NotificationTemplate() {}

    public String getId() { return id; }
    public String getEventType() { return eventType; }
    public NotificationChannel getChannel() { return channel; }
    public String getTitleTemplate() { return titleTemplate; }
    public String getBodyTemplate() { return bodyTemplate; }
    public NotificationSeverity getDefaultSeverity() { return defaultSeverity; }
    public boolean isActive() { return active; }
}
