package com.stockflow.inventory.repository;

import com.stockflow.inventory.entity.InventoryReservationItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InventoryReservationItemRepository extends JpaRepository<InventoryReservationItem, String> {
    List<InventoryReservationItem> findByReservationId(String reservationId);
    List<InventoryReservationItem> findByReservationIdIn(List<String> reservationIds);
}
