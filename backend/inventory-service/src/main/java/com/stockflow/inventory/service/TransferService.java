package com.stockflow.inventory.service;

import com.stockflow.inventory.dto.InventoryDtos.CreateTransferRequest;
import com.stockflow.inventory.dto.InventoryDtos.ReceiveTransferRequest;
import com.stockflow.inventory.dto.InventoryDtos.TransferItemRequest;
import com.stockflow.inventory.dto.InventoryDtos.TransferItemResponse;
import com.stockflow.inventory.dto.InventoryDtos.TransferReceiptLine;
import com.stockflow.inventory.dto.InventoryDtos.TransferResponse;
import com.stockflow.inventory.dto.PagedResponse;
import com.stockflow.inventory.entity.InventoryBalance;
import com.stockflow.inventory.entity.MovementType;
import com.stockflow.inventory.entity.StockLedgerEntry;
import com.stockflow.inventory.entity.StockTransfer;
import com.stockflow.inventory.entity.StockTransferItem;
import com.stockflow.inventory.entity.TransferStatus;
import com.stockflow.inventory.event.InventoryEventEnvelope;
import com.stockflow.inventory.event.InventoryEventOutboxService;
import com.stockflow.inventory.exception.InventoryException;
import com.stockflow.inventory.repository.InventoryBalanceRepository;
import com.stockflow.inventory.repository.StockLedgerRepository;
import com.stockflow.inventory.repository.StockTransferItemRepository;
import com.stockflow.inventory.repository.StockTransferRepository;
import com.stockflow.inventory.security.CorrelationIdFilter;
import org.slf4j.MDC;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class TransferService {

    private final StockTransferRepository transferRepo;
    private final StockTransferItemRepository itemRepo;
    private final InventoryBalanceRepository balanceRepo;
    private final StockLedgerRepository ledgerRepo;
    private final InventoryCoreService coreService;
    private final InventoryPolicyService policyService;
    private final InventoryEventOutboxService outboxService;
    private final IdempotencyService idempotencyService;

    public TransferService(
            StockTransferRepository transferRepo,
            StockTransferItemRepository itemRepo,
            InventoryBalanceRepository balanceRepo,
            StockLedgerRepository ledgerRepo,
            InventoryCoreService coreService,
            InventoryPolicyService policyService,
            InventoryEventOutboxService outboxService,
            IdempotencyService idempotencyService
    ) {
        this.transferRepo = transferRepo;
        this.itemRepo = itemRepo;
        this.balanceRepo = balanceRepo;
        this.ledgerRepo = ledgerRepo;
        this.coreService = coreService;
        this.policyService = policyService;
        this.outboxService = outboxService;
        this.idempotencyService = idempotencyService;
    }

    @Transactional
    public TransferResponse create(CreateTransferRequest req, String actorId) {
        for (TransferItemRequest line : req.items()) {
            if (line.sourceBinId().trim().equals(line.destinationBinId().trim())) {
                throw new InventoryException(HttpStatus.BAD_REQUEST, "SAME_SOURCE_AND_DESTINATION",
                        "Source and destination bin cannot be identical.");
            }
        }
        String number = "TRF-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        StockTransfer transfer = transferRepo.save(new StockTransfer(
                number, req.sourceWarehouseId(), req.destinationWarehouseId(), req.reason(), actorId));

        List<StockTransferItem> items = new ArrayList<>();
        for (TransferItemRequest line : req.items()) {
            items.add(itemRepo.save(new StockTransferItem(
                    transfer, line.productId(), line.sourceBinId(), line.destinationBinId(),
                    line.quantity(), line.unitOfMeasure())));
        }
        return toResponse(transfer, items);
    }

    @Transactional
    public TransferResponse request(String id, String actorId) {
        StockTransfer t = lockTransfer(id);
        assertTransition(t, TransferStatus.REQUESTED);
        t.setStatus(TransferStatus.REQUESTED);
        transferRepo.save(t);
        outboxService.enqueue(t.getId(), InventoryEventEnvelope.STOCK_TRANSFER_REQUESTED, actorId,
                Map.of("transferId", t.getId(), "transferNumber", t.getTransferNumber()));
        return toResponse(t, itemRepo.findByTransferId(id));
    }

    @Transactional
    public TransferResponse approve(String id, String actorId) {
        StockTransfer t = lockTransfer(id);
        assertTransition(t, TransferStatus.APPROVED);
        t.markApproved(actorId);
        transferRepo.save(t);
        return toResponse(t, itemRepo.findByTransferId(id));
    }

    @Transactional
    public TransferResponse cancel(String id, String actorId) {
        StockTransfer t = lockTransfer(id);
        assertTransition(t, TransferStatus.CANCELLED);
        t.setStatus(TransferStatus.CANCELLED);
        transferRepo.save(t);
        return toResponse(t, itemRepo.findByTransferId(id));
    }

    @Transactional
    public TransferResponse dispatch(String id, String idempotencyKey, String actorId) {
        String op = "TRANSFER_DISPATCH:" + id;
        String hash = idempotencyService.computeHash(Map.of("transferId", id));
        Optional<TransferResponse> cached = idempotencyService.checkExisting(idempotencyKey, op, hash, TransferResponse.class);
        if (cached.isPresent()) return cached.get();

        StockTransfer t = lockTransfer(id);
        assertTransition(t, TransferStatus.IN_TRANSIT);

        List<StockTransferItem> items = itemRepo.findByTransferId(id).stream()
                .sorted(Comparator.comparing(StockTransferItem::getProductId)
                        .thenComparing(StockTransferItem::getSourceBinId))
                .toList();

        for (StockTransferItem item : items) {
            InventoryBalance source = balanceRepo.findByProductIdAndBinIdForUpdate(item.getProductId(), item.getSourceBinId())
                    .orElseThrow(() -> new InventoryException(HttpStatus.CONFLICT, "INSUFFICIENT_STOCK",
                            "Source balance not found for product " + item.getProductId()));
            coreService.assertUnitCompatible(source, item.getUnitOfMeasure());

            BigDecimal qty = item.getRequestedQuantity();
            if (source.getAvailableQuantity().compareTo(qty) < 0) {
                throw new InventoryException(HttpStatus.CONFLICT, "INSUFFICIENT_AVAILABLE_STOCK",
                        "Insufficient available stock at source bin for product " + item.getProductId());
            }

            BigDecimal before = source.getOnHandQuantity();
            source.decreaseOnHand(qty);
            balanceRepo.save(source);
            item.markDispatched(qty);
            itemRepo.save(item);

            ledgerRepo.save(new StockLedgerEntry(
                    item.getProductId(), t.getSourceWarehouseId(), item.getSourceBinId(),
                    MovementType.TRANSFER_OUT, qty.negate(), before, source.getOnHandQuantity(),
                    item.getUnitOfMeasure(), "TRANSFER", t.getId(),
                    MDC.get(CorrelationIdFilter.MDC_KEY), idempotencyKey,
                    "TRANSFER_DISPATCH", "Dispatched transfer " + t.getTransferNumber(), actorId
            ));
            policyService.evaluateLowStock(source, actorId);
        }

        t.markDispatched();
        transferRepo.save(t);
        outboxService.enqueue(t.getId(), InventoryEventEnvelope.STOCK_TRANSFER_DISPATCHED, actorId,
                Map.of("transferId", t.getId(), "transferNumber", t.getTransferNumber()));

        TransferResponse response = toResponse(t, items);
        idempotencyService.saveResult(idempotencyKey, op, hash, HttpStatus.OK.value(), response);
        return response;
    }

    @Transactional
    public TransferResponse receive(String id, ReceiveTransferRequest req, String idempotencyKey, String actorId) {
        String op = "TRANSFER_RECEIVE:" + id;
        String hash = idempotencyService.computeHash(req);
        Optional<TransferResponse> cached = idempotencyService.checkExisting(idempotencyKey, op, hash, TransferResponse.class);
        if (cached.isPresent()) return cached.get();

        StockTransfer t = lockTransfer(id);
        if (t.getStatus() != TransferStatus.IN_TRANSIT && t.getStatus() != TransferStatus.PARTIALLY_RECEIVED) {
            throw new InventoryException(HttpStatus.CONFLICT, "TRANSFER_INVALID_STATE",
                    "Transfer cannot be received in status: " + t.getStatus());
        }

        List<StockTransferItem> items = itemRepo.findByTransferId(id);
        Map<String, StockTransferItem> byId = items.stream()
                .collect(java.util.stream.Collectors.toMap(StockTransferItem::getId, i -> i));

        List<TransferReceiptLine> sortedLines = req.items().stream()
                .sorted(Comparator.comparing(TransferReceiptLine::transferItemId))
                .toList();

        for (TransferReceiptLine line : sortedLines) {
            StockTransferItem item = byId.get(line.transferItemId());
            if (item == null) {
                throw new InventoryException(HttpStatus.NOT_FOUND, "TRANSFER_ITEM_NOT_FOUND",
                        "Transfer item not found: " + line.transferItemId());
            }
            BigDecimal qty = InventoryBalance.scale(line.receivedQuantity());
            if (qty.compareTo(item.getInTransitQuantity()) > 0) {
                throw new InventoryException(HttpStatus.CONFLICT, "RECEIPT_EXCEEDS_DISPATCHED",
                        "Received quantity exceeds remaining in-transit quantity.");
            }

            InventoryBalance dest = coreService.getOrCreateForUpdate(
                    item.getProductId(), t.getDestinationWarehouseId(), item.getDestinationBinId(), item.getUnitOfMeasure());
            coreService.assertUnitCompatible(dest, item.getUnitOfMeasure());

            BigDecimal before = dest.getOnHandQuantity();
            dest.increaseOnHand(qty);
            balanceRepo.save(dest);
            item.addReceived(qty);
            itemRepo.save(item);

            ledgerRepo.save(new StockLedgerEntry(
                    item.getProductId(), t.getDestinationWarehouseId(), item.getDestinationBinId(),
                    MovementType.TRANSFER_IN, qty, before, dest.getOnHandQuantity(),
                    item.getUnitOfMeasure(), "TRANSFER", t.getId(),
                    MDC.get(CorrelationIdFilter.MDC_KEY), idempotencyKey,
                    "TRANSFER_RECEIPT", req.notes(), actorId
            ));
            policyService.evaluateLowStock(dest, actorId);
        }

        boolean allReceived = items.stream().allMatch(i -> i.getInTransitQuantity().compareTo(BigDecimal.ZERO) == 0);
        if (allReceived) {
            t.markCompleted();
            outboxService.enqueue(t.getId(), InventoryEventEnvelope.STOCK_TRANSFER_COMPLETED, actorId,
                    Map.of("transferId", t.getId(), "transferNumber", t.getTransferNumber()));
        } else {
            t.markPartiallyReceived();
            outboxService.enqueue(t.getId(), InventoryEventEnvelope.STOCK_TRANSFER_RECEIVED, actorId,
                    Map.of("transferId", t.getId(), "transferNumber", t.getTransferNumber(), "partial", true));
        }
        transferRepo.save(t);

        TransferResponse response = toResponse(t, items);
        idempotencyService.saveResult(idempotencyKey, op, hash, HttpStatus.OK.value(), response);
        return response;
    }

    @Transactional(readOnly = true)
    public TransferResponse getById(String id) {
        StockTransfer t = transferRepo.findById(id)
                .orElseThrow(() -> new InventoryException(HttpStatus.NOT_FOUND, "TRANSFER_NOT_FOUND", "Transfer not found."));
        return toResponse(t, itemRepo.findByTransferId(id));
    }

    @Transactional(readOnly = true)
    public PagedResponse<TransferResponse> list(TransferStatus status, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100), Sort.by("createdAt").descending());
        Page<StockTransfer> result = (status == null) ? transferRepo.findAll(pageable) : transferRepo.findByStatus(status, pageable);
        List<String> ids = result.getContent().stream().map(StockTransfer::getId).toList();
        Map<String, List<StockTransferItem>> byTransfer = ids.isEmpty() ? Map.of()
                : itemRepo.findByTransferIdIn(ids).stream()
                .collect(java.util.stream.Collectors.groupingBy(i -> i.getTransfer().getId()));
        return new PagedResponse<>(
                result.getContent().stream().map(t -> toResponse(t, byTransfer.getOrDefault(t.getId(), List.of()))).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(),
                result.getTotalPages(), result.isFirst(), result.isLast()
        );
    }

    private StockTransfer lockTransfer(String id) {
        return transferRepo.findByIdForUpdate(id)
                .orElseThrow(() -> new InventoryException(HttpStatus.NOT_FOUND, "TRANSFER_NOT_FOUND", "Transfer not found."));
    }

    private void assertTransition(StockTransfer t, TransferStatus next) {
        if (!t.getStatus().canTransitionTo(next)) {
            throw new InventoryException(HttpStatus.CONFLICT, "TRANSFER_INVALID_STATE",
                    "Cannot transition transfer from " + t.getStatus() + " to " + next + ".");
        }
    }

    private TransferResponse toResponse(StockTransfer t, List<StockTransferItem> items) {
        List<TransferItemResponse> itemDtos = items.stream()
                .map(i -> new TransferItemResponse(
                        i.getId(), i.getProductId(), i.getSourceBinId(), i.getDestinationBinId(),
                        i.getRequestedQuantity(), i.getDispatchedQuantity(), i.getReceivedQuantity(),
                        i.getInTransitQuantity(), i.getUnitOfMeasure()))
                .toList();
        return new TransferResponse(
                t.getId(), t.getTransferNumber(), t.getSourceWarehouseId(), t.getDestinationWarehouseId(),
                t.getStatus(), t.getReason(), t.getRequestedBy(), t.getApprovedBy(),
                t.getDispatchedAt(), t.getReceivedAt(), t.getCreatedAt(), t.getUpdatedAt(), itemDtos
        );
    }
}
