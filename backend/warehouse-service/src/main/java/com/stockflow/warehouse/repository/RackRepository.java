package com.stockflow.warehouse.repository;

import com.stockflow.warehouse.entity.LocationStatus;
import com.stockflow.warehouse.entity.Rack;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RackRepository extends JpaRepository<Rack, String> {
    List<Rack> findByAisleIdInOrderByRackCodeAsc(List<String> aisleIds);
    List<Rack> findByAisleIdOrderByRackCodeAsc(String aisleId);
    boolean existsByAisleIdAndRackCodeIgnoreCase(String aisleId, String rackCode);
    boolean existsByAisleIdAndRackCodeIgnoreCaseAndIdNot(String aisleId, String rackCode, String id);
    boolean existsByAisleIdAndStatus(String aisleId, LocationStatus status);
}
