package com.stockflow.procurement.repository;

import com.stockflow.procurement.entity.PurchaseRequisitionItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PurchaseRequisitionItemRepository extends JpaRepository<PurchaseRequisitionItem, String> {
    List<PurchaseRequisitionItem> findByRequisitionId(String requisitionId);
    List<PurchaseRequisitionItem> findByRequisitionIdIn(List<String> requisitionIds);
}
