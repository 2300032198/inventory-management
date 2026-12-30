package com.stockflow.notification.repository;

import com.stockflow.notification.entity.NotificationChannel;
import com.stockflow.notification.entity.NotificationTemplate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface NotificationTemplateRepository extends JpaRepository<NotificationTemplate, String> {
    Optional<NotificationTemplate> findByEventTypeAndChannelAndActiveTrue(String eventType, NotificationChannel channel);
}
