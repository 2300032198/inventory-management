package com.stockflow.warehouse.repository;

import com.stockflow.warehouse.entity.LocationStatus;
import com.stockflow.warehouse.entity.Zone;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ZoneRepository extends JpaRepository<Zone, String> {
    List<Zone> findByWarehouseIdOrderByZoneCodeAsc(String warehouseId);
    boolean existsByWarehouseIdAndZoneCodeIgnoreCase(String warehouseId, String zoneCode);
    boolean existsByWarehouseIdAndZoneCodeIgnoreCaseAndIdNot(String warehouseId, String zoneCode, String id);
    boolean existsByWarehouseIdAndStatus(String warehouseId, LocationStatus status);
}
