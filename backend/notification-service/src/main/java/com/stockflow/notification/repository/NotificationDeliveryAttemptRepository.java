package com.stockflow.notification.repository;

import com.stockflow.notification.entity.NotificationDeliveryAttempt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationDeliveryAttemptRepository extends JpaRepository<NotificationDeliveryAttempt, String> {
    List<NotificationDeliveryAttempt> findByNotificationIdOrderByAttemptedAtDesc(String notificationId);
}
