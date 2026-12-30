package com.stockflow.warehouse.repository;

import com.stockflow.warehouse.entity.Aisle;
import com.stockflow.warehouse.entity.LocationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AisleRepository extends JpaRepository<Aisle, String> {
    List<Aisle> findByZoneIdInOrderByAisleCodeAsc(List<String> zoneIds);
    List<Aisle> findByZoneIdOrderByAisleCodeAsc(String zoneId);
    boolean existsByZoneIdAndAisleCodeIgnoreCase(String zoneId, String aisleCode);
    boolean existsByZoneIdAndAisleCodeIgnoreCaseAndIdNot(String zoneId, String aisleCode, String id);
    boolean existsByZoneIdAndStatus(String zoneId, LocationStatus status);
}
