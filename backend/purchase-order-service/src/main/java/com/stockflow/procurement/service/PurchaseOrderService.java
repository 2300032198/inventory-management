package com.stockflow.procurement.service;

import com.stockflow.procurement.config.ProcurementProperties;
import com.stockflow.procurement.dto.PagedResponse;
import com.stockflow.procurement.dto.ProcurementDtos.ApprovalActionRequest;
import com.stockflow.procurement.dto.ProcurementDtos.ApprovalResponse;
import com.stockflow.procurement.dto.ProcurementDtos.CreatePurchaseOrderRequest;
import com.stockflow.procurement.dto.ProcurementDtos.ProcurementSummaryResponse;
import com.stockflow.procurement.dto.ProcurementDtos.PurchaseOrderItemRequest;
import com.stockflow.procurement.dto.ProcurementDtos.PurchaseOrderItemResponse;
import com.stockflow.procurement.dto.ProcurementDtos.PurchaseOrderResponse;
import com.stockflow.procurement.dto.ProcurementDtos.StatusHistoryResponse;
import com.stockflow.procurement.dto.ProcurementDtos.UpdatePurchaseOrderRequest;
import com.stockflow.procurement.entity.ApprovalDecision;
import com.stockflow.procurement.entity.GrnStatus;
import com.stockflow.procurement.entity.OutboxStatus;
import com.stockflow.procurement.entity.PurchaseOrder;
import com.stockflow.procurement.entity.PurchaseOrderApproval;
import com.stockflow.procurement.entity.PurchaseOrderItem;
import com.stockflow.procurement.entity.PurchaseOrderStatus;
import com.stockflow.procurement.entity.PurchaseOrderStatusHistory;
import com.stockflow.procurement.entity.PurchaseRequisition;
import com.stockflow.procurement.entity.ReceiptIntegrationStatus;
import com.stockflow.procurement.entity.RequisitionStatus;
import com.stockflow.procurement.event.ProcurementOutboxService;
import com.stockflow.procurement.exception.ProcurementException;
import com.stockflow.procurement.repository.GoodsReceivingNoteRepository;
import com.stockflow.procurement.repository.PoOutboxEventRepository;
import com.stockflow.procurement.repository.PurchaseOrderApprovalRepository;
import com.stockflow.procurement.repository.PurchaseOrderItemRepository;
import com.stockflow.procurement.repository.PurchaseOrderReceiptRepository;
import com.stockflow.procurement.repository.PurchaseOrderRepository;
import com.stockflow.procurement.repository.PurchaseOrderStatusHistoryRepository;
import com.stockflow.procurement.repository.PurchaseRequisitionRepository;
import com.stockflow.procurement.security.CorrelationIdFilter;
import jakarta.persistence.criteria.Predicate;
import org.slf4j.MDC;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class PurchaseOrderService {

    private final PurchaseOrderRepository poRepo;
    private final PurchaseOrderItemRepository itemRepo;
    private final PurchaseOrderApprovalRepository approvalRepo;
    private final PurchaseOrderStatusHistoryRepository historyRepo;
    private final PurchaseRequisitionRepository reqRepo;
    private final GoodsReceivingNoteRepository grnRepo;
    private final PurchaseOrderReceiptRepository receiptRepo;
    private final PoOutboxEventRepository outboxRepo;
    private final SequenceService sequenceService;
    private final PoIdempotencyService idempotencyService;
    private final ProcurementOutboxService outboxService;
    private final ProcurementProperties properties;

    public PurchaseOrderService(PurchaseOrderRepository poRepo,
                                PurchaseOrderItemRepository itemRepo,
                                PurchaseOrderApprovalRepository approvalRepo,
                                PurchaseOrderStatusHistoryRepository historyRepo,
                                PurchaseRequisitionRepository reqRepo,
                                GoodsReceivingNoteRepository grnRepo,
                                PurchaseOrderReceiptRepository receiptRepo,
                                PoOutboxEventRepository outboxRepo,
                                SequenceService sequenceService,
                                PoIdempotencyService idempotencyService,
                                ProcurementOutboxService outboxService,
                                ProcurementProperties properties) {
        this.poRepo = poRepo;
        this.itemRepo = itemRepo;
        this.approvalRepo = approvalRepo;
        this.historyRepo = historyRepo;
        this.reqRepo = reqRepo;
        this.grnRepo = grnRepo;
        this.receiptRepo = receiptRepo;
        this.outboxRepo = outboxRepo;
        this.sequenceService = sequenceService;
        this.idempotencyService = idempotencyService;
        this.outboxService = outboxService;
        this.properties = properties;
    }

    @Transactional
    public PurchaseOrderResponse create(CreatePurchaseOrderRequest req,
                                        String supplierNameSnapshot,
                                        String warehouseNameSnapshot,
                                        Map<String, ExternalProcurementClient.ProductRef> productRefs,
                                        String idempotencyKey,
                                        String actorId) {
        String reqHash = idempotencyService.hashRequest(req);
        Optional<PurchaseOrderResponse> replay = idempotencyService.findReplay(
                idempotencyKey, "CREATE_PO", reqHash, PurchaseOrderResponse.class
        );
        if (replay.isPresent()) {
            return replay.get();
        }

        if (req.requisitionId() != null && !req.requisitionId().isBlank()) {
            PurchaseRequisition pr = reqRepo.findByIdForUpdate(req.requisitionId())
                    .orElseThrow(() -> new ProcurementException("REQUISITION_NOT_FOUND", "Requisition not found: " + req.requisitionId(), HttpStatus.NOT_FOUND));
            if (pr.getStatus() == RequisitionStatus.CANCELLED) {
                throw new ProcurementException("INVALID_REQUISITION_STATE", "Cannot create PO from requisition in status " + pr.getStatus(), HttpStatus.CONFLICT);
            }
            pr.setStatus(RequisitionStatus.CONVERTED_TO_PO, actorId);
            reqRepo.save(pr);
        }

        String poNumber = sequenceService.nextNumber(SequenceService.PO_SEQ, "PO");
        PurchaseOrder po = new PurchaseOrder(
                poNumber, req.requisitionId(), req.supplierId(), supplierNameSnapshot,
                req.deliveryWarehouseId(), warehouseNameSnapshot, req.orderDate(),
                req.expectedDeliveryDate(), req.currency(), req.paymentTerms(),
                req.deliveryInstructions(), req.notes(), actorId
        );
        po = poRepo.save(po);

        List<PurchaseOrderItem> items = saveItemsAndRecalculate(po, req.items(), productRefs);
        po = poRepo.save(po);
        recordHistory(po, null, PurchaseOrderStatus.DRAFT, actorId, "Purchase order created");

        outboxService.enqueue(po.getId(), po.getVersion(), "PurchaseOrderCreated", actorId, Map.of(
                "purchaseOrderId", po.getId(),
                "poNumber", po.getPoNumber(),
                "supplierId", po.getSupplierId(),
                "warehouseId", po.getDeliveryWarehouseId(),
                "totalAmount", po.getTotalAmount().toPlainString(),
                "currency", po.getCurrency()
        ));

        PurchaseOrderResponse response = toResponse(po, items);
        idempotencyService.saveRecord(idempotencyKey, "CREATE_PO", reqHash, HttpStatus.CREATED.value(), response);
        return response;
    }

    @Transactional
    public PurchaseOrderResponse updateDraft(String id,
                                             UpdatePurchaseOrderRequest req,
                                             Map<String, ExternalProcurementClient.ProductRef> productRefs,
                                             String actorId) {
        PurchaseOrder po = lockOrder(id);
        if (!po.getStatus().isEditable()) {
            throw new ProcurementException("PO_NOT_EDITABLE", "Purchase order cannot be edited in status " + po.getStatus(), HttpStatus.CONFLICT);
        }
        po.updateDraft(req.expectedDeliveryDate(), req.currency(), req.paymentTerms(), req.deliveryInstructions(), req.notes(), actorId);
        List<PurchaseOrderItem> items;
        if (req.items() != null && !req.items().isEmpty()) {
            List<PurchaseOrderItem> existing = itemRepo.findByPurchaseOrderId(id);
            itemRepo.deleteAll(existing);
            itemRepo.flush();
            items = saveItemsAndRecalculate(po, req.items(), productRefs);
        } else {
            items = itemRepo.findByPurchaseOrderId(id);
        }
        po = poRepo.save(po);
        return toResponse(po, items);
    }

    @Transactional
    public PurchaseOrderResponse submit(String id, String actorId) {
        PurchaseOrder po = lockOrder(id);
        transition(po, PurchaseOrderStatus.PENDING_APPROVAL, actorId, "Submitted for approval");
        po = poRepo.save(po);

        outboxService.enqueue(po.getId(), po.getVersion(), "PurchaseOrderSubmitted", actorId, Map.of(
                "purchaseOrderId", po.getId(),
                "poNumber", po.getPoNumber(),
                "totalAmount", po.getTotalAmount().toPlainString(),
                "currency", po.getCurrency(),
                "submittedBy", actorId
        ));
        return toResponse(po, itemRepo.findByPurchaseOrderId(id));
    }

    @Transactional
    public PurchaseOrderResponse approve(String id, ApprovalActionRequest req, String actorId) {
        PurchaseOrder po = lockOrder(id);
        checkExpectedVersion(po, req != null ? req.expectedVersion() : null);
        if (po.getStatus() != PurchaseOrderStatus.PENDING_APPROVAL) {
            throw new ProcurementException("INVALID_STATE", "Only PENDING_APPROVAL orders can be approved", HttpStatus.CONFLICT);
        }
        if (properties.approval() != null && properties.approval().preventSelfApproval()
                && actorId != null && actorId.equals(po.getCreatedBy())) {
            throw new ProcurementException("SELF_APPROVAL_FORBIDDEN", "Creators cannot approve their own purchase order", HttpStatus.FORBIDDEN);
        }

        int seq = approvalRepo.findByPurchaseOrderIdOrderByApprovalSequenceAsc(id).size() + 1;
        approvalRepo.save(new PurchaseOrderApproval(po, actorId, ApprovalDecision.APPROVED,
                req != null ? req.comments() : null, seq, po.getVersion() == null ? 0L : po.getVersion()));

        transition(po, PurchaseOrderStatus.APPROVED, actorId, req != null ? req.comments() : "Approved");
        po = poRepo.save(po);

        outboxService.enqueue(po.getId(), po.getVersion(), "PurchaseOrderApproved", actorId, Map.of(
                "purchaseOrderId", po.getId(),
                "poNumber", po.getPoNumber(),
                "approvedBy", actorId,
                "createdBy", po.getCreatedBy() == null ? "" : po.getCreatedBy(),
                "totalAmount", po.getTotalAmount().toPlainString(),
                "currency", po.getCurrency()
        ));
        return toResponse(po, itemRepo.findByPurchaseOrderId(id));
    }

    @Transactional
    public PurchaseOrderResponse reject(String id, ApprovalActionRequest req, String actorId) {
        PurchaseOrder po = lockOrder(id);
        checkExpectedVersion(po, req != null ? req.expectedVersion() : null);
        if (po.getStatus() != PurchaseOrderStatus.PENDING_APPROVAL) {
            throw new ProcurementException("INVALID_STATE", "Only PENDING_APPROVAL orders can be rejected", HttpStatus.CONFLICT);
        }

        int seq = approvalRepo.findByPurchaseOrderIdOrderByApprovalSequenceAsc(id).size() + 1;
        approvalRepo.save(new PurchaseOrderApproval(po, actorId, ApprovalDecision.REJECTED,
                req != null ? req.comments() : null, seq, po.getVersion() == null ? 0L : po.getVersion()));

        transition(po, PurchaseOrderStatus.REJECTED, actorId, req != null ? req.comments() : "Rejected");
        po = poRepo.save(po);

        outboxService.enqueue(po.getId(), po.getVersion(), "PurchaseOrderRejected", actorId, Map.of(
                "purchaseOrderId", po.getId(),
                "poNumber", po.getPoNumber(),
                "rejectedBy", actorId,
                "createdBy", po.getCreatedBy() == null ? "" : po.getCreatedBy(),
                "comments", req != null && req.comments() != null ? req.comments() : ""
        ));
        return toResponse(po, itemRepo.findByPurchaseOrderId(id));
    }

    @Transactional
    public PurchaseOrderResponse requestChanges(String id, ApprovalActionRequest req, String actorId) {
        PurchaseOrder po = lockOrder(id);
        checkExpectedVersion(po, req != null ? req.expectedVersion() : null);
        if (po.getStatus() != PurchaseOrderStatus.PENDING_APPROVAL) {
            throw new ProcurementException("INVALID_STATE", "Only PENDING_APPROVAL orders can request changes", HttpStatus.CONFLICT);
        }
        int seq = approvalRepo.findByPurchaseOrderIdOrderByApprovalSequenceAsc(id).size() + 1;
        approvalRepo.save(new PurchaseOrderApproval(po, actorId, ApprovalDecision.CHANGES_REQUESTED,
                req != null ? req.comments() : null, seq, po.getVersion() == null ? 0L : po.getVersion()));

        transition(po, PurchaseOrderStatus.CHANGES_REQUESTED, actorId, req != null ? req.comments() : "Changes requested");
        po = poRepo.save(po);
        return toResponse(po, itemRepo.findByPurchaseOrderId(id));
    }

    @Transactional
    public PurchaseOrderResponse cancel(String id, String reason, String actorId) {
        PurchaseOrder po = lockOrder(id);
        transition(po, PurchaseOrderStatus.CANCELLED, actorId, reason == null ? "Cancelled" : reason);
        po = poRepo.save(po);

        outboxService.enqueue(po.getId(), po.getVersion(), "PurchaseOrderCancelled", actorId, Map.of(
                "purchaseOrderId", po.getId(),
                "poNumber", po.getPoNumber(),
                "cancelledBy", actorId,
                "reason", reason == null ? "" : reason
        ));
        return toResponse(po, itemRepo.findByPurchaseOrderId(id));
    }

    @Transactional
    public PurchaseOrderResponse close(String id, String actorId) {
        PurchaseOrder po = lockOrder(id);
        transition(po, PurchaseOrderStatus.CLOSED, actorId, "Closed after full receipt");
        po = poRepo.save(po);
        return toResponse(po, itemRepo.findByPurchaseOrderId(id));
    }

    @Transactional(readOnly = true)
    public PurchaseOrderResponse getById(String id) {
        PurchaseOrder po = poRepo.findById(id)
                .orElseThrow(() -> new ProcurementException("PO_NOT_FOUND", "Purchase order not found: " + id, HttpStatus.NOT_FOUND));
        return toResponse(po, itemRepo.findByPurchaseOrderId(id));
    }

    @Transactional(readOnly = true)
    public PagedResponse<PurchaseOrderResponse> list(PurchaseOrderStatus status, String supplierId, String search, Pageable pageable) {
        Specification<PurchaseOrder> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) predicates.add(cb.equal(root.get("status"), status));
            if (supplierId != null && !supplierId.isBlank()) predicates.add(cb.equal(root.get("supplierId"), supplierId.trim()));
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("poNumber")), pattern),
                        cb.like(cb.lower(root.get("supplierNameSnapshot")), pattern)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<PurchaseOrder> page = poRepo.findAll(spec, pageable);
        List<PurchaseOrderResponse> content = page.getContent().stream()
                .map(po -> toResponse(po, itemRepo.findByPurchaseOrderId(po.getId())))
                .toList();
        return new PagedResponse<>(content, page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }

    @Transactional(readOnly = true)
    public ProcurementSummaryResponse summary() {
        return new ProcurementSummaryResponse(
                poRepo.countByStatus(PurchaseOrderStatus.DRAFT),
                poRepo.countByStatus(PurchaseOrderStatus.PENDING_APPROVAL),
                poRepo.countByStatus(PurchaseOrderStatus.APPROVED),
                poRepo.countByStatus(PurchaseOrderStatus.PARTIALLY_RECEIVED),
                poRepo.countByStatus(PurchaseOrderStatus.FULLY_RECEIVED),
                poRepo.countByStatus(PurchaseOrderStatus.CLOSED),
                poRepo.countByStatus(PurchaseOrderStatus.CANCELLED),
                grnRepo.countByStatus(GrnStatus.DRAFT),
                grnRepo.countByStatus(GrnStatus.ACCEPTED),
                receiptRepo.countByIntegrationStatus(ReceiptIntegrationStatus.PENDING)
                        + receiptRepo.countByIntegrationStatus(ReceiptIntegrationStatus.RETRY_PENDING),
                receiptRepo.countByIntegrationStatus(ReceiptIntegrationStatus.FAILED),
                outboxRepo.countByStatus(OutboxStatus.PENDING)
        );
    }

    PurchaseOrder lockOrder(String id) {
        return poRepo.findByIdForUpdate(id)
                .orElseThrow(() -> new ProcurementException("PO_NOT_FOUND", "Purchase order not found: " + id, HttpStatus.NOT_FOUND));
    }

    void transition(PurchaseOrder po, PurchaseOrderStatus target, String actorId, String reason) {
        PurchaseOrderStatus current = po.getStatus();
        if (!current.canTransitionTo(target)) {
            throw new ProcurementException("INVALID_PO_TRANSITION",
                    "Cannot transition purchase order from " + current + " to " + target, HttpStatus.CONFLICT);
        }
        po.setStatus(target, actorId);
        recordHistory(po, current, target, actorId, reason);
    }

    void recordHistory(PurchaseOrder po, PurchaseOrderStatus from, PurchaseOrderStatus to, String actorId, String reason) {
        historyRepo.save(new PurchaseOrderStatusHistory(po, from, to, actorId, reason, MDC.get(CorrelationIdFilter.MDC_KEY)));
    }

    private void checkExpectedVersion(PurchaseOrder po, Long expectedVersion) {
        if (expectedVersion != null && po.getVersion() != null && !po.getVersion().equals(expectedVersion)) {
            throw new ProcurementException("VERSION_CONFLICT",
                    "Purchase order was modified concurrently (expected version " + expectedVersion + ", actual " + po.getVersion() + ")",
                    HttpStatus.CONFLICT);
        }
    }

    private List<PurchaseOrderItem> saveItemsAndRecalculate(PurchaseOrder po,
                                                            List<PurchaseOrderItemRequest> requests,
                                                            Map<String, ExternalProcurementClient.ProductRef> productRefs) {
        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal tax = BigDecimal.ZERO;
        BigDecimal discount = BigDecimal.ZERO;
        BigDecimal total = BigDecimal.ZERO;
        List<PurchaseOrderItem> saved = new ArrayList<>();
        for (PurchaseOrderItemRequest itemReq : requests) {
            ExternalProcurementClient.ProductRef ref = productRefs == null ? null : productRefs.get(itemReq.productId());
            String uom = itemReq.unitOfMeasure() != null && !itemReq.unitOfMeasure().isBlank()
                    ? itemReq.unitOfMeasure()
                    : (ref != null ? ref.unitOfMeasure() : "EACH");
            PurchaseOrderItem item = new PurchaseOrderItem(
                    po,
                    itemReq.productId(),
                    ref != null ? ref.sku() : null,
                    ref != null ? ref.name() : null,
                    uom,
                    itemReq.orderedQuantity(),
                    itemReq.unitPrice(),
                    itemReq.taxRate(),
                    itemReq.lineDiscount(),
                    itemReq.notes()
            );
            item = itemRepo.save(item);
            saved.add(item);
            subtotal = subtotal.add(item.computeLineSubtotal());
            tax = tax.add(item.computeLineTax());
            discount = discount.add(item.getLineDiscount());
            total = total.add(item.getLineTotal());
        }
        po.applyTotals(subtotal, tax, discount, total);
        return saved;
    }

    private PurchaseOrderResponse toResponse(PurchaseOrder po, List<PurchaseOrderItem> items) {
        List<PurchaseOrderItemResponse> itemDtos = items.stream()
                .map(i -> new PurchaseOrderItemResponse(
                        i.getId(), i.getProductId(), i.getProductSkuSnapshot(), i.getProductNameSnapshot(),
                        i.getUnitOfMeasure(), i.getOrderedQuantity(), i.getReceivedQuantity(),
                        i.getOutstandingQuantity(), i.getUnitPrice(), i.getTaxRate(), i.getLineDiscount(),
                        i.getLineTotal(), i.getNotes()
                )).toList();
        List<ApprovalResponse> approvals = approvalRepo.findByPurchaseOrderIdOrderByApprovalSequenceAsc(po.getId()).stream()
                .map(a -> new ApprovalResponse(
                        a.getId(), a.getApproverId(), a.getDecision(), a.getComments(),
                        a.getApprovalSequence(), a.getPoVersion(), a.getDecidedAt()
                )).toList();
        List<StatusHistoryResponse> history = historyRepo.findByPurchaseOrderIdOrderByChangedAtAsc(po.getId()).stream()
                .map(h -> new StatusHistoryResponse(
                        h.getId(), h.getFromStatus(), h.getToStatus(), h.getChangedBy(),
                        h.getReason(), h.getCorrelationId(), h.getChangedAt()
                )).toList();
        return new PurchaseOrderResponse(
                po.getId(), po.getPoNumber(), po.getRequisitionId(), po.getSupplierId(),
                po.getSupplierNameSnapshot(), po.getDeliveryWarehouseId(), po.getWarehouseNameSnapshot(),
                po.getOrderDate(), po.getExpectedDeliveryDate(), po.getCurrency(),
                po.getSubtotalAmount(), po.getTaxAmount(), po.getDiscountAmount(), po.getTotalAmount(),
                po.getPaymentTerms(), po.getDeliveryInstructions(), po.getNotes(),
                po.getStatus(), po.getVersion(), po.getCreatedAt(), po.getUpdatedAt(),
                po.getCreatedBy(), po.getUpdatedBy(), itemDtos, approvals, history
        );
    }
}
