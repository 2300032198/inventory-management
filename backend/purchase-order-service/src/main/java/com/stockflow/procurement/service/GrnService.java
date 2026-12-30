package com.stockflow.procurement.service;

import com.stockflow.procurement.config.ProcurementProperties;
import com.stockflow.procurement.dto.PagedResponse;
import com.stockflow.procurement.dto.ProcurementDtos.CreateGrnRequest;
import com.stockflow.procurement.dto.ProcurementDtos.GrnItemRequest;
import com.stockflow.procurement.dto.ProcurementDtos.GrnItemResponse;
import com.stockflow.procurement.dto.ProcurementDtos.GrnResponse;
import com.stockflow.procurement.dto.ProcurementDtos.ReceiptIntegrationResponse;
import com.stockflow.procurement.entity.GoodsReceivingNote;
import com.stockflow.procurement.entity.GoodsReceivingNoteItem;
import com.stockflow.procurement.entity.GrnStatus;
import com.stockflow.procurement.entity.PurchaseOrder;
import com.stockflow.procurement.entity.PurchaseOrderItem;
import com.stockflow.procurement.entity.PurchaseOrderReceipt;
import com.stockflow.procurement.entity.PurchaseOrderStatus;
import com.stockflow.procurement.entity.PurchaseRequisition;
import com.stockflow.procurement.event.ProcurementOutboxService;
import com.stockflow.procurement.exception.ProcurementException;
import com.stockflow.procurement.repository.GoodsReceivingNoteItemRepository;
import com.stockflow.procurement.repository.GoodsReceivingNoteRepository;
import com.stockflow.procurement.repository.PurchaseOrderItemRepository;
import com.stockflow.procurement.repository.PurchaseOrderReceiptRepository;
import com.stockflow.procurement.repository.PurchaseOrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class GrnService {

    private static final Logger log = LoggerFactory.getLogger(GrnService.class);

    private final GoodsReceivingNoteRepository grnRepo;
    private final GoodsReceivingNoteItemRepository grnItemRepo;
    private final PurchaseOrderRepository poRepo;
    private final PurchaseOrderItemRepository poItemRepo;
    private final PurchaseOrderReceiptRepository receiptRepo;
    private final PurchaseOrderService poService;
    private final SequenceService sequenceService;
    private final ProcurementOutboxService outboxService;
    private final ExternalProcurementClient externalClient;
    private final ProcurementProperties properties;

    public GrnService(GoodsReceivingNoteRepository grnRepo,
                      GoodsReceivingNoteItemRepository grnItemRepo,
                      PurchaseOrderRepository poRepo,
                      PurchaseOrderItemRepository poItemRepo,
                      PurchaseOrderReceiptRepository receiptRepo,
                      PurchaseOrderService poService,
                      SequenceService sequenceService,
                      ProcurementOutboxService outboxService,
                      ExternalProcurementClient externalClient,
                      ProcurementProperties properties) {
        this.grnRepo = grnRepo;
        this.grnItemRepo = grnItemRepo;
        this.poRepo = poRepo;
        this.poItemRepo = poItemRepo;
        this.receiptRepo = receiptRepo;
        this.poService = poService;
        this.sequenceService = sequenceService;
        this.outboxService = outboxService;
        this.externalClient = externalClient;
        this.properties = properties;
    }

    @Transactional
    public GrnResponse create(CreateGrnRequest req, String actorId) {
        PurchaseOrder po = poRepo.findByIdForUpdate(req.purchaseOrderId())
                .orElseThrow(() -> new ProcurementException("PO_NOT_FOUND", "Purchase order not found: " + req.purchaseOrderId(), HttpStatus.NOT_FOUND));
        if (!po.getStatus().isReceivable()) {
            throw new ProcurementException("PO_NOT_RECEIVABLE",
                    "GRN can only be created for APPROVED or PARTIALLY_RECEIVED purchase orders (current=" + po.getStatus() + ")",
                    HttpStatus.CONFLICT);
        }

        Map<String, PurchaseOrderItem> poItems = poItemRepo.findByPurchaseOrderId(po.getId()).stream()
                .collect(Collectors.toMap(PurchaseOrderItem::getId, Function.identity()));

        boolean allowOverReceipt = properties.approval() != null && properties.approval().allowOverReceipt();
        String grnNumber = sequenceService.nextNumber(SequenceService.GRN_SEQ, "GRN");
        GoodsReceivingNote grn = new GoodsReceivingNote(grnNumber, po, po.getDeliveryWarehouseId(), actorId, req.notes());
        grn = grnRepo.save(grn);

        List<GoodsReceivingNoteItem> savedItems = new ArrayList<>();
        for (GrnItemRequest itemReq : req.items()) {
            PurchaseOrderItem poItem = poItems.get(itemReq.purchaseOrderItemId());
            if (poItem == null) {
                throw new ProcurementException("PO_ITEM_NOT_FOUND", "Purchase order item not found on PO: " + itemReq.purchaseOrderItemId(), HttpStatus.BAD_REQUEST);
            }
            BigDecimal received = PurchaseRequisition.scaleMoney(itemReq.receivedQuantity());
            BigDecimal accepted = PurchaseRequisition.scaleMoney(itemReq.acceptedQuantity());
            BigDecimal rejected = PurchaseRequisition.scaleMoney(itemReq.rejectedQuantity());
            BigDecimal damaged = PurchaseRequisition.scaleMoney(itemReq.damagedQuantity());

            if (accepted.add(rejected).add(damaged).compareTo(received) != 0) {
                throw new ProcurementException("GRN_QUANTITY_MISMATCH",
                        "accepted + rejected + damaged must equal received quantity for item " + poItem.getId(),
                        HttpStatus.UNPROCESSABLE_ENTITY);
            }
            if (!allowOverReceipt && accepted.compareTo(poItem.getOutstandingQuantity()) > 0) {
                throw new ProcurementException("OVER_RECEIPT_NOT_ALLOWED",
                        "Accepted quantity (" + accepted + ") exceeds outstanding quantity (" + poItem.getOutstandingQuantity() + ")",
                        HttpStatus.UNPROCESSABLE_ENTITY);
            }

            savedItems.add(grnItemRepo.save(new GoodsReceivingNoteItem(
                    grn, poItem, itemReq.destinationBinId(), received, accepted, rejected, damaged,
                    itemReq.batchNumber(), itemReq.expiryDate(), itemReq.notes()
            )));
        }

        outboxService.enqueue(grn.getId(), grn.getVersion(), "GoodsReceivingNoteCreated", actorId, Map.of(
                "grnId", grn.getId(),
                "grnNumber", grn.getGrnNumber(),
                "purchaseOrderId", po.getId(),
                "poNumber", po.getPoNumber()
        ));
        return toResponse(grn, savedItems, List.of());
    }

    @Transactional
    public GrnResponse accept(String grnId, String notes, String actorId) {
        GoodsReceivingNote grn = grnRepo.findByIdForUpdate(grnId)
                .orElseThrow(() -> new ProcurementException("GRN_NOT_FOUND", "GRN not found: " + grnId, HttpStatus.NOT_FOUND));
        if (grn.getStatus() != GrnStatus.DRAFT && grn.getStatus() != GrnStatus.SUBMITTED) {
            throw new ProcurementException("INVALID_GRN_STATE", "GRN cannot be accepted from status " + grn.getStatus(), HttpStatus.CONFLICT);
        }

        PurchaseOrder po = poRepo.findByIdForUpdate(grn.getPurchaseOrder().getId())
                .orElseThrow(() -> new ProcurementException("PO_NOT_FOUND", "Purchase order not found", HttpStatus.NOT_FOUND));

        List<GoodsReceivingNoteItem> items = grnItemRepo.findByGrnId(grnId);
        List<PurchaseOrderReceipt> createdReceipts = new ArrayList<>();
        boolean allowOverReceipt = properties.approval() != null && properties.approval().allowOverReceipt();

        for (GoodsReceivingNoteItem item : items) {
            PurchaseOrderItem poItem = item.getPurchaseOrderItem();
            if (!allowOverReceipt && item.getAcceptedQuantity().compareTo(poItem.getOutstandingQuantity()) > 0) {
                throw new ProcurementException("OVER_RECEIPT_NOT_ALLOWED",
                        "Accepted quantity exceeds current outstanding quantity on PO item " + poItem.getId(),
                        HttpStatus.CONFLICT);
            }
            if (item.getAcceptedQuantity().compareTo(BigDecimal.ZERO) > 0) {
                poItem.addReceivedQuantity(item.getAcceptedQuantity());
                poItemRepo.save(poItem);

                String idempotencyKey = "GRN-" + grn.getId() + "-" + item.getId();
                PurchaseOrderReceipt receipt = new PurchaseOrderReceipt(
                        grn.getId(), item.getId(), po.getId(), item.getProductId(),
                        grn.getWarehouseId(), item.getDestinationBinId(), item.getUnitOfMeasure(),
                        item.getAcceptedQuantity(), idempotencyKey
                );
                createdReceipts.add(receiptRepo.save(receipt));
            }
        }

        grn.markInspected(GrnStatus.ACCEPTED, actorId);
        grnRepo.save(grn);

        // Determine PO receipt completion status
        List<PurchaseOrderItem> allPoItems = poItemRepo.findByPurchaseOrderId(po.getId());
        boolean allReceived = allPoItems.stream().allMatch(i -> i.getReceivedQuantity().compareTo(i.getOrderedQuantity()) >= 0);
        PurchaseOrderStatus targetPoStatus = allReceived ? PurchaseOrderStatus.FULLY_RECEIVED : PurchaseOrderStatus.PARTIALLY_RECEIVED;
        poService.transition(po, targetPoStatus, actorId, "GRN " + grn.getGrnNumber() + " accepted");
        poRepo.save(po);

        outboxService.enqueue(grn.getId(), grn.getVersion(), "GoodsReceivingNoteAccepted", actorId, Map.of(
                "grnId", grn.getId(),
                "grnNumber", grn.getGrnNumber(),
                "purchaseOrderId", po.getId(),
                "poNumber", po.getPoNumber(),
                "poStatus", targetPoStatus.name()
        ));
        outboxService.enqueue(po.getId(), po.getVersion(),
                allReceived ? "PurchaseOrderFullyReceived" : "PurchaseOrderPartiallyReceived",
                actorId, Map.of(
                        "purchaseOrderId", po.getId(),
                        "poNumber", po.getPoNumber(),
                        "grnNumber", grn.getGrnNumber(),
                        "createdBy", po.getCreatedBy() == null ? "" : po.getCreatedBy()
                ));

        return toResponse(grn, items, createdReceipts);
    }

    @Transactional
    public void dispatchSingleReceipt(String receiptId, String bearerToken) {
        int maxRetries = properties.receiptRetry() != null ? Math.max(1, properties.receiptRetry().maxRetries()) : 5;
        PurchaseOrderReceipt receipt = receiptRepo.findById(receiptId).orElse(null);
        if (receipt == null) return;
        receipt.markProcessing();
        receiptRepo.saveAndFlush(receipt);
        try {
            ExternalProcurementClient.InventoryReceiptResult res = externalClient.postInventoryReceipt(
                    receipt.getProductId(),
                    receipt.getWarehouseId(),
                    receipt.getBinId(),
                    receipt.getAcceptedQuantity(),
                    receipt.getUnitOfMeasure(),
                    receipt.getGrnId(),
                    "GRN acceptance receipt",
                    receipt.getIdempotencyKey(),
                    bearerToken
            );
            receipt.markSucceeded(res.balanceId());
        } catch (Exception ex) {
            log.warn("Immediate inventory receipt dispatch failed receiptId={}: {}", receiptId, ex.getMessage());
            receipt.markFailed(ex.getMessage(), maxRetries);
        }
        receiptRepo.save(receipt);
    }

    @Transactional
    public GrnResponse reject(String grnId, String notes, String actorId) {
        GoodsReceivingNote grn = grnRepo.findByIdForUpdate(grnId)
                .orElseThrow(() -> new ProcurementException("GRN_NOT_FOUND", "GRN not found: " + grnId, HttpStatus.NOT_FOUND));
        if (grn.getStatus() != GrnStatus.DRAFT && grn.getStatus() != GrnStatus.SUBMITTED) {
            throw new ProcurementException("INVALID_GRN_STATE", "GRN cannot be rejected from status " + grn.getStatus(), HttpStatus.CONFLICT);
        }
        grn.markInspected(GrnStatus.REJECTED, actorId);
        grnRepo.save(grn);

        outboxService.enqueue(grn.getId(), grn.getVersion(), "GoodsReceivingNoteRejected", actorId, Map.of(
                "grnId", grn.getId(),
                "grnNumber", grn.getGrnNumber(),
                "purchaseOrderId", grn.getPurchaseOrder().getId(),
                "poNumber", grn.getPurchaseOrder().getPoNumber()
        ));
        return toResponse(grn, grnItemRepo.findByGrnId(grnId), List.of());
    }

    @Transactional(readOnly = true)
    public GrnResponse getById(String id) {
        GoodsReceivingNote grn = grnRepo.findById(id)
                .orElseThrow(() -> new ProcurementException("GRN_NOT_FOUND", "GRN not found: " + id, HttpStatus.NOT_FOUND));
        return toResponse(grn, grnItemRepo.findByGrnId(id), receiptRepo.findByGrnId(id));
    }

    @Transactional(readOnly = true)
    public PagedResponse<GrnResponse> list(GrnStatus status, Pageable pageable) {
        Page<GoodsReceivingNote> page = status == null
                ? grnRepo.findAll(pageable)
                : grnRepo.findByStatus(status, pageable);
        List<GrnResponse> content = page.getContent().stream()
                .map(g -> toResponse(g, grnItemRepo.findByGrnId(g.getId()), receiptRepo.findByGrnId(g.getId())))
                .toList();
        return new PagedResponse<>(content, page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }

    private GrnResponse toResponse(GoodsReceivingNote g, List<GoodsReceivingNoteItem> items, List<PurchaseOrderReceipt> receipts) {
        List<GrnItemResponse> itemDtos = items.stream()
                .map(i -> new GrnItemResponse(
                        i.getId(), i.getPurchaseOrderItem().getId(), i.getProductId(),
                        i.getDestinationBinId(), i.getUnitOfMeasure(), i.getReceivedQuantity(),
                        i.getAcceptedQuantity(), i.getRejectedQuantity(), i.getDamagedQuantity(),
                        i.getBatchNumber(), i.getExpiryDate(), i.getNotes()
                )).toList();
        List<ReceiptIntegrationResponse> receiptDtos = receipts.stream()
                .map(r -> new ReceiptIntegrationResponse(
                        r.getId(), r.getGrnItemId(), r.getProductId(), r.getWarehouseId(), r.getBinId(),
                        r.getUnitOfMeasure(), r.getAcceptedQuantity(), r.getIdempotencyKey(),
                        r.getIntegrationStatus(), r.getAttemptCount(), r.getNextAttemptAt(),
                        r.getLastError(), r.getInventoryBalanceId(), r.getCompletedAt()
                )).toList();
        return new GrnResponse(
                g.getId(), g.getGrnNumber(), g.getPurchaseOrder().getId(), g.getPurchaseOrder().getPoNumber(),
                g.getWarehouseId(), g.getStatus(), g.getReceivedBy(), g.getInspectedBy(),
                g.getReceivedAt(), g.getInspectedAt(), g.getNotes(), g.getVersion(),
                g.getCreatedAt(), g.getUpdatedAt(), itemDtos, receiptDtos
        );
    }
}
