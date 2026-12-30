package com.stockflow.notification.dto;

import com.stockflow.notification.entity.DeliveryStatus;
import com.stockflow.notification.entity.NotificationChannel;
import com.stockflow.notification.entity.NotificationSeverity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class NotificationDtos {
    private NotificationDtos() {}

    public record NotificationResponse(
            String id,
            String eventId,
            String eventType,
            NotificationChannel channel,
            NotificationSeverity severity,
            String title,
            String message,
            String referenceType,
            String referenceId,
            boolean read,
            Instant readAt,
            DeliveryStatus deliveryStatus,
            Instant createdAt
    ) {}

    public record UnreadCountResponse(long unreadCount) {}

    public record PreferenceResponse(
            String id,
            String eventType,
            boolean inAppEnabled,
            boolean emailEnabled,
            Instant updatedAt
    ) {}

    public record UpdatePreferenceRequest(
            @NotBlank @Size(max = 64) String eventType,
            boolean inAppEnabled,
            boolean emailEnabled
    ) {}
}
