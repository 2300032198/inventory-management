package com.stockflow.procurement.repository;

import com.stockflow.procurement.entity.PurchaseRequisition;
import com.stockflow.procurement.entity.RequisitionStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PurchaseRequisitionRepository extends JpaRepository<PurchaseRequisition, String>, JpaSpecificationExecutor<PurchaseRequisition> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM PurchaseRequisition r WHERE r.id = :id")
    Optional<PurchaseRequisition> findByIdForUpdate(@Param("id") String id);

    Page<PurchaseRequisition> findByStatus(RequisitionStatus status, Pageable pageable);
    Page<PurchaseRequisition> findByRequesterId(String requesterId, Pageable pageable);
}
