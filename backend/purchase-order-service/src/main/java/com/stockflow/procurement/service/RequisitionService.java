package com.stockflow.procurement.service;

import com.stockflow.procurement.dto.PagedResponse;
import com.stockflow.procurement.dto.ProcurementDtos.CreateRequisitionRequest;
import com.stockflow.procurement.dto.ProcurementDtos.RequisitionItemRequest;
import com.stockflow.procurement.dto.ProcurementDtos.RequisitionItemResponse;
import com.stockflow.procurement.dto.ProcurementDtos.RequisitionResponse;
import com.stockflow.procurement.entity.PurchaseRequisition;
import com.stockflow.procurement.entity.PurchaseRequisitionItem;
import com.stockflow.procurement.entity.RequisitionStatus;
import com.stockflow.procurement.event.ProcurementOutboxService;
import com.stockflow.procurement.exception.ProcurementException;
import com.stockflow.procurement.repository.PurchaseRequisitionItemRepository;
import com.stockflow.procurement.repository.PurchaseRequisitionRepository;
import jakarta.persistence.criteria.Predicate;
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

@Service
public class RequisitionService {

    private final PurchaseRequisitionRepository reqRepo;
    private final PurchaseRequisitionItemRepository itemRepo;
    private final SequenceService sequenceService;
    private final ProcurementOutboxService outboxService;

    public RequisitionService(PurchaseRequisitionRepository reqRepo,
                              PurchaseRequisitionItemRepository itemRepo,
                              SequenceService sequenceService,
                              ProcurementOutboxService outboxService) {
        this.reqRepo = reqRepo;
        this.itemRepo = itemRepo;
        this.sequenceService = sequenceService;
        this.outboxService = outboxService;
    }

    @Transactional
    public RequisitionResponse create(CreateRequisitionRequest req, String actorId) {
        String number = sequenceService.nextNumber(SequenceService.REQUISITION_SEQ, "PR");
        PurchaseRequisition entity = new PurchaseRequisition(number, actorId, req.warehouseId(), req.currency(), req.notes());
        entity = reqRepo.save(entity);

        BigDecimal total = BigDecimal.ZERO;
        List<PurchaseRequisitionItem> savedItems = new ArrayList<>();
        for (RequisitionItemRequest itemReq : req.items()) {
            PurchaseRequisitionItem item = new PurchaseRequisitionItem(
                    entity, itemReq.productId(), itemReq.supplierId(), itemReq.unitOfMeasure(),
                    itemReq.requestedQuantity(), itemReq.estimatedUnitPrice(), itemReq.notes()
            );
            savedItems.add(itemRepo.save(item));
            total = total.add(item.getLineEstimate());
        }
        entity.updateEstimatedTotal(total, actorId);
        entity = reqRepo.save(entity);

        outboxService.enqueue(entity.getId(), entity.getVersion(), "PurchaseRequisitionCreated", actorId, Map.of(
                "requisitionId", entity.getId(),
                "requisitionNumber", entity.getRequisitionNumber(),
                "requesterId", actorId,
                "estimatedTotal", entity.getEstimatedTotal().toPlainString(),
                "currency", entity.getCurrency()
        ));
        return toResponse(entity, savedItems);
    }

    @Transactional
    public RequisitionResponse submit(String id, String actorId) {
        PurchaseRequisition entity = reqRepo.findByIdForUpdate(id)
                .orElseThrow(() -> new ProcurementException("REQUISITION_NOT_FOUND", "Requisition not found: " + id, HttpStatus.NOT_FOUND));
        if (entity.getStatus() != RequisitionStatus.DRAFT) {
            throw new ProcurementException("INVALID_STATE", "Only DRAFT requisitions can be submitted", HttpStatus.CONFLICT);
        }
        List<PurchaseRequisitionItem> items = itemRepo.findByRequisitionId(id);
        if (items.isEmpty()) {
            throw new ProcurementException("EMPTY_REQUISITION", "Cannot submit a requisition with no items", HttpStatus.UNPROCESSABLE_ENTITY);
        }
        entity.setStatus(RequisitionStatus.SUBMITTED, actorId);
        entity = reqRepo.save(entity);

        outboxService.enqueue(entity.getId(), entity.getVersion(), "PurchaseRequisitionSubmitted", actorId, Map.of(
                "requisitionId", entity.getId(),
                "requisitionNumber", entity.getRequisitionNumber(),
                "requesterId", entity.getRequesterId(),
                "estimatedTotal", entity.getEstimatedTotal().toPlainString()
        ));
        return toResponse(entity, items);
    }

    @Transactional
    public RequisitionResponse cancel(String id, String actorId) {
        PurchaseRequisition entity = reqRepo.findByIdForUpdate(id)
                .orElseThrow(() -> new ProcurementException("REQUISITION_NOT_FOUND", "Requisition not found: " + id, HttpStatus.NOT_FOUND));
        if (entity.getStatus() == RequisitionStatus.CONVERTED_TO_PO || entity.getStatus() == RequisitionStatus.CANCELLED) {
            throw new ProcurementException("INVALID_STATE", "Requisition cannot be cancelled from status " + entity.getStatus(), HttpStatus.CONFLICT);
        }
        entity.setStatus(RequisitionStatus.CANCELLED, actorId);
        entity = reqRepo.save(entity);
        return toResponse(entity, itemRepo.findByRequisitionId(id));
    }

    @Transactional(readOnly = true)
    public RequisitionResponse getById(String id) {
        PurchaseRequisition entity = reqRepo.findById(id)
                .orElseThrow(() -> new ProcurementException("REQUISITION_NOT_FOUND", "Requisition not found: " + id, HttpStatus.NOT_FOUND));
        return toResponse(entity, itemRepo.findByRequisitionId(id));
    }

    @Transactional(readOnly = true)
    public PagedResponse<RequisitionResponse> list(RequisitionStatus status, String requesterId, Pageable pageable) {
        Specification<PurchaseRequisition> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) predicates.add(cb.equal(root.get("status"), status));
            if (requesterId != null && !requesterId.isBlank()) predicates.add(cb.equal(root.get("requesterId"), requesterId.trim()));
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<PurchaseRequisition> page = reqRepo.findAll(spec, pageable);
        List<RequisitionResponse> content = page.getContent().stream()
                .map(r -> toResponse(r, itemRepo.findByRequisitionId(r.getId())))
                .toList();
        return new PagedResponse<>(content, page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }

    private RequisitionResponse toResponse(PurchaseRequisition r, List<PurchaseRequisitionItem> items) {
        List<RequisitionItemResponse> itemResponses = items.stream()
                .map(i -> new RequisitionItemResponse(
                        i.getId(), i.getProductId(), i.getSupplierId(), i.getUnitOfMeasure(),
                        i.getRequestedQuantity(), i.getEstimatedUnitPrice(), i.getLineEstimate(), i.getNotes()
                )).toList();
        return new RequisitionResponse(
                r.getId(), r.getRequisitionNumber(), r.getRequesterId(), r.getWarehouseId(),
                r.getStatus(), r.getCurrency(), r.getEstimatedTotal(), r.getNotes(),
                r.getVersion(), r.getCreatedAt(), r.getUpdatedAt(), itemResponses
        );
    }
}
