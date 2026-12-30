package com.stockflow.warehouse.repository;

import com.stockflow.warehouse.entity.LocationStatus;
import com.stockflow.warehouse.entity.Shelf;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ShelfRepository extends JpaRepository<Shelf, String> {
    List<Shelf> findByRackIdInOrderByLevelNumberAscShelfCodeAsc(List<String> rackIds);
    List<Shelf> findByRackIdOrderByLevelNumberAscShelfCodeAsc(String rackId);
    boolean existsByRackIdAndShelfCodeIgnoreCase(String rackId, String shelfCode);
    boolean existsByRackIdAndShelfCodeIgnoreCaseAndIdNot(String rackId, String shelfCode, String id);
    boolean existsByRackIdAndStatus(String rackId, LocationStatus status);
}
