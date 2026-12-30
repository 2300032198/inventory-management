package com.stockflow.inventory.repository;

import com.stockflow.inventory.entity.StockTransferItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StockTransferItemRepository extends JpaRepository<StockTransferItem, String> {
    List<StockTransferItem> findByTransferId(String transferId);
    List<StockTransferItem> findByTransferIdIn(List<String> transferIds);
}
