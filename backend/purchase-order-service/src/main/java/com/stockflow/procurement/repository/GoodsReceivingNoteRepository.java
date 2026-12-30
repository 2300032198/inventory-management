package com.stockflow.procurement.repository;

import com.stockflow.procurement.entity.GoodsReceivingNote;
import com.stockflow.procurement.entity.GrnStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface GoodsReceivingNoteRepository extends JpaRepository<GoodsReceivingNote, String> {

    interface GrnProcessingTimestampProjection {
        Instant getReceivedAt();
        Instant getInspectedAt();
    }

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT g FROM GoodsReceivingNote g WHERE g.id = :id")
    Optional<GoodsReceivingNote> findByIdForUpdate(@Param("id") String id);

    List<GoodsReceivingNote> findByPurchaseOrderIdOrderByCreatedAtDesc(String purchaseOrderId);
    Page<GoodsReceivingNote> findByStatus(GrnStatus status, Pageable pageable);
    long countByStatus(GrnStatus status);

    @Query("""
            SELECT g.receivedAt AS receivedAt, g.inspectedAt AS inspectedAt
            FROM GoodsReceivingNote g
            WHERE g.status = :status
              AND g.receivedAt IS NOT NULL
              AND g.inspectedAt IS NOT NULL
            """)
    List<GrnProcessingTimestampProjection> findAcceptedProcessingTimestamps(@Param("status") GrnStatus status);
}
