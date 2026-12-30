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

    long countByStatus(OutboxStatus status);
}
