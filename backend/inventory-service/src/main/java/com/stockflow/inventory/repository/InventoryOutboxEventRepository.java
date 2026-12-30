package com.stockflow.inventory.repository;

import com.stockflow.inventory.entity.InventoryOutboxEvent;
import com.stockflow.inventory.entity.OutboxStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface InventoryOutboxEventRepository extends JpaRepository<InventoryOutboxEvent, String> {
    @Query("SELECT e FROM InventoryOutboxEvent e WHERE e.status = :status AND (e.nextAttemptAt IS NULL OR e.nextAttemptAt <= :now) ORDER BY e.createdAt ASC")
    List<InventoryOutboxEvent> findReadyToPublish(
            @Param("status") OutboxStatus status,
            @Param("now") Instant now,
            Pageable pageable
    );

    @Query(value = """
            SELECT * FROM inventory_outbox_events
            WHERE status = :status
              AND (next_attempt_at IS NULL OR next_attempt_at <= :now)
            ORDER BY created_at ASC
            LIMIT :batchSize
            FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    List<InventoryOutboxEvent> findReadyToPublishSkipLocked(
            @Param("status") String status,
            @Param("now") Instant now,
            @Param("batchSize") int batchSize
    );

    long countByStatus(OutboxStatus status);
}
