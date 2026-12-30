package com.stockflow.procurement.repository;

import com.stockflow.procurement.entity.OutboxStatus;
import com.stockflow.procurement.entity.PoOutboxEvent;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface PoOutboxEventRepository extends JpaRepository<PoOutboxEvent, String> {
    @Query("SELECT e FROM PoOutboxEvent e WHERE e.status = :status AND (e.nextAttemptAt IS NULL OR e.nextAttemptAt <= :now) ORDER BY e.createdAt ASC")
    List<PoOutboxEvent> findReadyToPublish(@Param("status") OutboxStatus status, @Param("now") Instant now, Pageable pageable);

    @Query(value = """
            SELECT * FROM purchase_order_outbox_events
            WHERE status = :status
              AND (next_attempt_at IS NULL OR next_attempt_at <= :now)
            ORDER BY created_at ASC
            LIMIT :batchSize
            FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    List<PoOutboxEvent> findReadyToPublishSkipLocked(
            @Param("status") String status,
            @Param("now") Instant now,
            @Param("batchSize") int batchSize
    );

    long countByStatus(OutboxStatus status);
}
