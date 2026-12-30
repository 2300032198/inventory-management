package com.stockflow.procurement.repository;

import com.stockflow.procurement.entity.PoIdempotencyRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PoIdempotencyRepository extends JpaRepository<PoIdempotencyRecord, String> {
    Optional<PoIdempotencyRecord> findByIdempotencyKeyAndOperationType(String idempotencyKey, String operationType);
}
