package com.stockflow.procurement.repository;

import com.stockflow.procurement.entity.PurchaseOrder;
import com.stockflow.procurement.entity.PurchaseOrderStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, String>, JpaSpecificationExecutor<PurchaseOrder> {

    interface OrderSummaryProjection {
        long getTotalCount();
        BigDecimal getTotalValue();
        BigDecimal getOpenCommitmentValue();
        long getPendingApprovalCount();
        long getApprovedCount();
        long getRejectedCount();
        long getPartiallyReceivedCount();
        long getFullyReceivedCount();
    }

    interface SupplierSpendProjection {
        String getSupplierId();
        String getSupplierName();
        long getOrderCount();
        BigDecimal getTotalValue();
    }

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM PurchaseOrder p WHERE p.id = :id")
    Optional<PurchaseOrder> findByIdForUpdate(@Param("id") String id);

    Optional<PurchaseOrder> findByPoNumber(String poNumber);
    long countByStatus(PurchaseOrderStatus status);

    @Query("""
            SELECT COUNT(p) AS totalCount,
                   COALESCE(SUM(CASE WHEN p.status NOT IN :excludedStatuses THEN COALESCE(p.totalAmount, 0) ELSE 0 END), 0) AS totalValue,
                   COALESCE(SUM(CASE WHEN p.status IN :openStatuses THEN COALESCE(p.totalAmount, 0) ELSE 0 END), 0) AS openCommitmentValue,
                   COALESCE(SUM(CASE WHEN p.status = :pendingStatus THEN 1 ELSE 0 END), 0) AS pendingApprovalCount,
                   COALESCE(SUM(CASE WHEN p.status = :approvedStatus THEN 1 ELSE 0 END), 0) AS approvedCount,
                   COALESCE(SUM(CASE WHEN p.status = :rejectedStatus THEN 1 ELSE 0 END), 0) AS rejectedCount,
                   COALESCE(SUM(CASE WHEN p.status = :partialStatus THEN 1 ELSE 0 END), 0) AS partiallyReceivedCount,
                   COALESCE(SUM(CASE WHEN p.status = :fullStatus THEN 1 ELSE 0 END), 0) AS fullyReceivedCount
            FROM PurchaseOrder p
            """)
    OrderSummaryProjection getOrderSummary(
            @Param("excludedStatuses") Collection<PurchaseOrderStatus> excludedStatuses,
            @Param("openStatuses") Collection<PurchaseOrderStatus> openStatuses,
            @Param("pendingStatus") PurchaseOrderStatus pendingStatus,
            @Param("approvedStatus") PurchaseOrderStatus approvedStatus,
            @Param("rejectedStatus") PurchaseOrderStatus rejectedStatus,
            @Param("partialStatus") PurchaseOrderStatus partialStatus,
            @Param("fullStatus") PurchaseOrderStatus fullStatus
    );

    @Query("""
            SELECT p.supplierId AS supplierId,
                   MAX(COALESCE(p.supplierNameSnapshot, p.supplierId)) AS supplierName,
                   COUNT(p) AS orderCount,
                   COALESCE(SUM(COALESCE(p.totalAmount, 0)), 0) AS totalValue
            FROM PurchaseOrder p
            WHERE p.status NOT IN :excludedStatuses
            GROUP BY p.supplierId
            ORDER BY COALESCE(SUM(COALESCE(p.totalAmount, 0)), 0) DESC
            """)
    List<SupplierSpendProjection> findTopSuppliers(
            @Param("excludedStatuses") Collection<PurchaseOrderStatus> excludedStatuses,
            Pageable pageable
    );
}
