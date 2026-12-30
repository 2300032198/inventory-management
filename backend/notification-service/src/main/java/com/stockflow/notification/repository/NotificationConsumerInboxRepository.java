package com.stockflow.notification.repository;

import com.stockflow.notification.entity.NotificationConsumerInbox;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationConsumerInboxRepository extends JpaRepository<NotificationConsumerInbox, String> {}
