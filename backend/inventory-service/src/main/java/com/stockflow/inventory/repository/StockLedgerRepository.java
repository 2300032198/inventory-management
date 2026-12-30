package com.stockflow.inventory.repository;

import com.stockflow.inventory.entity.StockLedgerEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface StockLedgerRepository
        extends JpaRepository<StockLedgerEntry, String>, JpaSpecificationExecutor<StockLedgerEntry> {

    Optional<StockLedgerEntry> findByMovementId(String movementId);
    List<StockLedgerEntry> findByProductIdAndBinIdOrderByOccurredAtAsc(String productId, String binId);
    List<StockLedgerEntry> findByProductIdOrderByOccurredAtAsc(String productId);
    List<StockLedgerEntry> findByWarehouseIdOrderByOccurredAtAsc(String warehouseId);
    List<StockLedgerEntry> findByBinIdOrderByOccurredAtAsc(String binId);
}
