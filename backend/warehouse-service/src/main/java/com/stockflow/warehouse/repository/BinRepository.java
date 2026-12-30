package com.stockflow.warehouse.repository;

import com.stockflow.warehouse.entity.Bin;
import com.stockflow.warehouse.entity.LocationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BinRepository extends JpaRepository<Bin, String> {
    List<Bin> findByWarehouseIdOrderByLocationPathAsc(String warehouseId);
    List<Bin> findByShelfIdOrderByBinCodeAsc(String shelfId);
    Optional<Bin> findByLocationPathIgnoreCase(String locationPath);
    Optional<Bin> findByBarcode(String barcode);
    boolean existsByShelfIdAndBinCodeIgnoreCase(String shelfId, String binCode);
    boolean existsByShelfIdAndBinCodeIgnoreCaseAndIdNot(String shelfId, String binCode, String id);
    boolean existsByLocationPathIgnoreCase(String locationPath);
    boolean existsByLocationPathIgnoreCaseAndIdNot(String locationPath, String id);
    boolean existsByBarcode(String barcode);
    boolean existsByBarcodeAndIdNot(String barcode, String id);
    boolean existsByShelfIdAndStatus(String shelfId, LocationStatus status);
}
