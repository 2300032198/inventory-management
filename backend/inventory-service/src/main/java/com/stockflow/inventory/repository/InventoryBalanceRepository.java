package com.stockflow.inventory.repository;

import com.stockflow.inventory.entity.InventoryBalance;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface InventoryBalanceRepository
        extends JpaRepository<InventoryBalance, String>, JpaSpecificationExecutor<InventoryBalance> {

    Optional<InventoryBalance> findByProductIdAndBinId(String productId, String binId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM InventoryBalance b WHERE b.productId = :productId AND b.binId = :binId")
    Optional<InventoryBalance> findByProductIdAndBinIdForUpdate(
            @Param("productId") String productId,
            @Param("binId") String binId
    );

    List<InventoryBalance> findByProductId(String productId);
    List<InventoryBalance> findByWarehouseId(String warehouseId);
    List<InventoryBalance> findByBinId(String binId);
    Page<InventoryBalance> findByProductId(String productId, Pageable pageable);
    Page<InventoryBalance> findByWarehouseId(String warehouseId, Pageable pageable);
    Page<InventoryBalance> findByBinId(String binId, Pageable pageable);
}
