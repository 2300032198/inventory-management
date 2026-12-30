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
}
