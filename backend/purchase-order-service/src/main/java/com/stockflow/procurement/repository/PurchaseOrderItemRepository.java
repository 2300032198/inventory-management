package com.stockflow.procurement.repository;

import com.stockflow.procurement.entity.PurchaseOrderItem;
import com.stockflow.procurement.entity.PurchaseOrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

public interface PurchaseOrderItemRepository extends JpaRepository<PurchaseOrderItem, String> {
    List<PurchaseOrderItem> findByPurchaseOrderId(String purchaseOrderId);
    List<PurchaseOrderItem> findByPurchaseOrderIdIn(List<String> purchaseOrderIds);

    @Query("""
            SELECT COALESCE(SUM(CASE WHEN i.orderedQuantity > i.receivedQuantity THEN i.orderedQuantity - i.receivedQuantity ELSE 0 END), 0)
            FROM PurchaseOrderItem i
            JOIN i.purchaseOrder p
            WHERE p.status IN :receivableStatuses
            """)
    BigDecimal sumOutstandingReceivableQuantity(@Param("receivableStatuses") Collection<PurchaseOrderStatus> receivableStatuses);
}
