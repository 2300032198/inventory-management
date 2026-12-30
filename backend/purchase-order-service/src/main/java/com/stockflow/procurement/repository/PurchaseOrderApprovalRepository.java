package com.stockflow.procurement.repository;

import com.stockflow.procurement.entity.PurchaseOrderApproval;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PurchaseOrderApprovalRepository extends JpaRepository<PurchaseOrderApproval, String> {
    List<PurchaseOrderApproval> findByPurchaseOrderIdOrderByApprovalSequenceAsc(String purchaseOrderId);
    boolean existsByPurchaseOrderIdAndApproverIdAndPoVersion(String poId, String approverId, long poVersion);
}
