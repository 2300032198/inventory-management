package com.stockflow.inventory.repository;

import com.stockflow.inventory.entity.IdempotencyRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface IdempotencyRecordRepository extends JpaRepository<IdempotencyRecord, String> {
    Optional<IdempotencyRecord> findByIdempotencyKeyAndOperationType(String idempotencyKey, String operationType);
}
