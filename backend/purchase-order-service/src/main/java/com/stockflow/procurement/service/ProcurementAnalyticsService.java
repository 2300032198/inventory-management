package com.stockflow.procurement.service;

import com.stockflow.procurement.entity.GrnStatus;
import com.stockflow.procurement.entity.PurchaseOrderStatus;
import com.stockflow.procurement.repository.GoodsReceivingNoteRepository;
import com.stockflow.procurement.repository.GoodsReceivingNoteRepository.GrnProcessingTimestampProjection;
import com.stockflow.procurement.repository.PurchaseOrderItemRepository;
import com.stockflow.procurement.repository.PurchaseOrderRepository;
import com.stockflow.procurement.repository.PurchaseOrderRepository.OrderSummaryProjection;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Service
public class ProcurementAnalyticsService {

    private static final Set<PurchaseOrderStatus> EXCLUDED_SPEND_STATUSES =
            EnumSet.of(PurchaseOrderStatus.CANCELLED, PurchaseOrderStatus.REJECTED);
    private static final Set<PurchaseOrderStatus> OPEN_COMMITMENT_STATUSES =
            EnumSet.of(PurchaseOrderStatus.APPROVED, PurchaseOrderStatus.PARTIALLY_RECEIVED);
    private static final int TOP_SUPPLIERS_LIMIT = 5;

    public record SupplierSpend(String supplierId, String supplierName, long orderCount, BigDecimal totalValue) {}

    public record ProcurementAnalyticsResponse(
            long totalPurchaseOrders,
            BigDecimal totalPurchaseOrderValue,
            BigDecimal openCommitmentValue,
            long pendingApprovalCount,
            long approvedCount,
            long rejectedCount,
            long partiallyReceivedCount,
            long fullyReceivedCount,
            BigDecimal totalOutstandingQuantity,
            double averageGrnProcessingMinutes,
            List<SupplierSpend> topSuppliers
    ) {}

    private final PurchaseOrderRepository poRepo;
    private final PurchaseOrderItemRepository poItemRepo;
    private final GoodsReceivingNoteRepository grnRepo;

    public ProcurementAnalyticsService(PurchaseOrderRepository poRepo,
                                       PurchaseOrderItemRepository poItemRepo,
                                       GoodsReceivingNoteRepository grnRepo) {
        this.poRepo = poRepo;
        this.poItemRepo = poItemRepo;
        this.grnRepo = grnRepo;
    }

    @Transactional(readOnly = true)
    public ProcurementAnalyticsResponse compute() {
        OrderSummaryProjection summary = poRepo.getOrderSummary(
                EXCLUDED_SPEND_STATUSES,
                OPEN_COMMITMENT_STATUSES,
                PurchaseOrderStatus.PENDING_APPROVAL,
                PurchaseOrderStatus.APPROVED,
                PurchaseOrderStatus.REJECTED,
                PurchaseOrderStatus.PARTIALLY_RECEIVED,
                PurchaseOrderStatus.FULLY_RECEIVED
        );

        BigDecimal totalValue = summary != null && summary.getTotalValue() != null
                ? summary.getTotalValue()
                : BigDecimal.ZERO;
        BigDecimal openCommitment = summary != null && summary.getOpenCommitmentValue() != null
                ? summary.getOpenCommitmentValue()
                : BigDecimal.ZERO;

        BigDecimal outstandingQty = poItemRepo.sumOutstandingReceivableQuantity(OPEN_COMMITMENT_STATUSES);
        if (outstandingQty == null) {
            outstandingQty = BigDecimal.ZERO;
        }

        List<GrnProcessingTimestampProjection> grnTimestamps =
                grnRepo.findAcceptedProcessingTimestamps(GrnStatus.ACCEPTED);
        double avgMinutes = grnTimestamps.isEmpty() ? 0.0 : grnTimestamps.stream()
                .mapToLong(g -> Math.max(0L, Duration.between(g.getReceivedAt(), g.getInspectedAt()).toMinutes()))
                .average()
                .orElse(0.0);

        List<SupplierSpend> topSuppliers = poRepo
                .findTopSuppliers(EXCLUDED_SPEND_STATUSES, PageRequest.of(0, TOP_SUPPLIERS_LIMIT))
                .stream()
                .map(s -> new SupplierSpend(
                        s.getSupplierId(),
                        s.getSupplierName() != null ? s.getSupplierName() : s.getSupplierId(),
                        s.getOrderCount(),
                        (s.getTotalValue() == null ? BigDecimal.ZERO : s.getTotalValue()).setScale(2, RoundingMode.HALF_UP)
                ))
                .toList();

        return new ProcurementAnalyticsResponse(
                summary != null ? summary.getTotalCount() : 0L,
                totalValue.setScale(2, RoundingMode.HALF_UP),
                openCommitment.setScale(2, RoundingMode.HALF_UP),
                summary != null ? summary.getPendingApprovalCount() : 0L,
                summary != null ? summary.getApprovedCount() : 0L,
                summary != null ? summary.getRejectedCount() : 0L,
                summary != null ? summary.getPartiallyReceivedCount() : 0L,
                summary != null ? summary.getFullyReceivedCount() : 0L,
                outstandingQty.setScale(4, RoundingMode.HALF_UP),
                Math.round(avgMinutes * 100.0) / 100.0,
                topSuppliers
        );
    }
}
