package com.stockflow.inventory.repository;

import com.stockflow.inventory.entity.InventoryReconciliation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InventoryReconciliationRepository extends JpaRepository<InventoryReconciliation, String> {
    Page<InventoryReconciliation> findAllByOrderByStartedAtDesc(Pageable pageable);
}
