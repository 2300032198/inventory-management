package com.stockflow.procurement.repository;

import com.stockflow.procurement.entity.GoodsReceivingNoteItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GoodsReceivingNoteItemRepository extends JpaRepository<GoodsReceivingNoteItem, String> {
    List<GoodsReceivingNoteItem> findByGrnId(String grnId);
    List<GoodsReceivingNoteItem> findByGrnIdIn(List<String> grnIds);
}
