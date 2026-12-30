package com.stockflow.notification.repository;

import com.stockflow.notification.entity.NotificationDlqReplayHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationDlqReplayHistoryRepository extends JpaRepository<NotificationDlqReplayHistory, String> {
    List<NotificationDlqReplayHistory> findByDlqRecordIdOrderByReplayedAtDesc(String dlqRecordId);
}
