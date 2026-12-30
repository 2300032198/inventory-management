package com.stockflow.inventory.repository;

import com.stockflow.inventory.entity.InventoryReservation;
import com.stockflow.inventory.entity.ReservationStatus;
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

public interface InventoryReservationRepository extends JpaRepository<InventoryReservation, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM InventoryReservation r WHERE r.id = :id")
    Optional<InventoryReservation> findByIdForUpdate(@Param("id") String id);

    Page<InventoryReservation> findByStatus(ReservationStatus status, Pageable pageable);

    @Query("SELECT r FROM InventoryReservation r WHERE r.status IN ('ACTIVE', 'PARTIALLY_CONSUMED') AND r.expiresAt IS NOT NULL AND r.expiresAt <= :now ORDER BY r.expiresAt ASC")
    List<InventoryReservation> findExpired(@Param("now") Instant now, Pageable pageable);
}
