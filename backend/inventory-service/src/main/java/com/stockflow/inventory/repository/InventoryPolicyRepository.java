package com.stockflow.inventory.repository;

import com.stockflow.inventory.entity.InventoryPolicy;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InventoryPolicyRepository extends JpaRepository<InventoryPolicy, String> {
    Optional<InventoryPolicy> findByProductIdAndWarehouseIdAndBinIdAndActiveTrue(String productId, String warehouseId, String binId);
    Optional<InventoryPolicy> findByProductIdAndWarehouseIdAndBinIdIsNullAndActiveTrue(String productId, String warehouseId);
    List<InventoryPolicy> findByActiveTrue();
}
