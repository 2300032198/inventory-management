package com.stockflow.procurement.repository;

import com.stockflow.procurement.entity.PurchaseOrderReceipt;
import com.stockflow.procurement.entity.ReceiptIntegrationStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface PurchaseOrderReceiptRepository extends JpaRepository<PurchaseOrderReceipt, String> {

    List<PurchaseOrderReceipt> findByGrnId(String grnId);

    @Query("SELECT r FROM PurchaseOrderReceipt r WHERE r.integrationStatus IN ('PENDING', 'RETRY_PENDING') AND (r.nextAttemptAt IS NULL OR r.nextAttemptAt <= :now) ORDER BY r.createdAt ASC")
    List<PurchaseOrderReceipt> findReadyToDispatch(@Param("now") Instant now, Pageable pageable);

    long countByIntegrationStatus(ReceiptIntegrationStatus status);
}
