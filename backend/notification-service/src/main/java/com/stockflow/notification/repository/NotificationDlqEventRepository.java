package com.stockflow.notification.repository;

import com.stockflow.notification.entity.NotificationDlqEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface NotificationDlqEventRepository extends JpaRepository<NotificationDlqEvent, String> {
    Optional<NotificationDlqEvent> findByEventId(String eventId);
    Page<NotificationDlqEvent> findByStatusOrderByFailedAtDesc(String status, Pageable pageable);
    Page<NotificationDlqEvent> findAllByOrderByFailedAtDesc(Pageable pageable);
    long countByStatus(String status);
}
