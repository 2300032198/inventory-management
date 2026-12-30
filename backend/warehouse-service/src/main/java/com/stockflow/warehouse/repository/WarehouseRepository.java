package com.stockflow.warehouse.repository;

import com.stockflow.warehouse.entity.Warehouse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface WarehouseRepository extends JpaRepository<Warehouse, String>, JpaSpecificationExecutor<Warehouse> {
    Optional<Warehouse> findByWarehouseCodeIgnoreCase(String warehouseCode);
    boolean existsByWarehouseCodeIgnoreCase(String warehouseCode);
    boolean existsByWarehouseCodeIgnoreCaseAndIdNot(String warehouseCode, String id);
}
