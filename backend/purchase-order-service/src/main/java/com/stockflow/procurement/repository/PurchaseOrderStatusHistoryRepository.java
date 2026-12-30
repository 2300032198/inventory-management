package com.stockflow.procurement.repository;

import com.stockflow.procurement.entity.PurchaseOrderStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PurchaseOrderStatusHistoryRepository extends JpaRepository<PurchaseOrderStatusHistory, String> {
    List<PurchaseOrderStatusHistory> findByPurchaseOrderIdOrderByChangedAtAsc(String purchaseOrderId);
}
