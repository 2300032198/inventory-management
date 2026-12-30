package com.stockflow.inventory.service;

import com.stockflow.inventory.dto.InventoryDtos.CreateReservationRequest;
import com.stockflow.inventory.dto.InventoryDtos.ReservationActionItem;
import com.stockflow.inventory.dto.InventoryDtos.ReservationActionRequest;
import com.stockflow.inventory.dto.InventoryDtos.ReservationItemRequest;
import com.stockflow.inventory.dto.InventoryDtos.ReservationItemResponse;
import com.stockflow.inventory.dto.InventoryDtos.ReservationResponse;
import com.stockflow.inventory.dto.PagedResponse;
import com.stockflow.inventory.entity.InventoryBalance;
import com.stockflow.inventory.entity.InventoryReservation;
import com.stockflow.inventory.entity.InventoryReservationItem;
import com.stockflow.inventory.entity.MovementType;
import com.stockflow.inventory.entity.ReservationStatus;
import com.stockflow.inventory.entity.StockLedgerEntry;
import com.stockflow.inventory.event.InventoryEventEnvelope;
import com.stockflow.inventory.event.InventoryEventOutboxService;
import com.stockflow.inventory.exception.InventoryException;
import com.stockflow.inventory.repository.InventoryBalanceRepository;
import com.stockflow.inventory.repository.InventoryReservationItemRepository;
import com.stockflow.inventory.repository.InventoryReservationRepository;
import com.stockflow.inventory.repository.StockLedgerRepository;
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
public class ReservationService {

    private final InventoryReservationRepository reservationRepo;
    private final InventoryReservationItemRepository itemRepo;
    private final InventoryBalanceRepository balanceRepo;
    private final StockLedgerRepository ledgerRepo;
    private final InventoryEventOutboxService outboxService;
    private final InventoryPolicyService policyService;
    private final IdempotencyService idempotencyService;

    public ReservationService(
            InventoryReservationRepository reservationRepo,
            InventoryReservationItemRepository itemRepo,
            InventoryBalanceRepository balanceRepo,
            StockLedgerRepository ledgerRepo,
            InventoryEventOutboxService outboxService,
            InventoryPolicyService policyService,
            IdempotencyService idempotencyService
    ) {
        this.reservationRepo = reservationRepo;
        this.itemRepo = itemRepo;
        this.balanceRepo = balanceRepo;
        this.ledgerRepo = ledgerRepo;
        this.outboxService = outboxService;
        this.policyService = policyService;
        this.idempotencyService = idempotencyService;
    }

    @Transactional
    public ReservationResponse create(CreateReservationRequest req, String idempotencyKey, String actorId) {
        String op = "RESERVATION_CREATE";
        String hash = idempotencyService.computeHash(req);
        Optional<ReservationResponse> cached = idempotencyService.checkExisting(idempotencyKey, op, hash, ReservationResponse.class);
        if (cached.isPresent()) return cached.get();

        // Deterministic lock ordering by (productId, binId) to prevent deadlocks
        List<ReservationItemRequest> sortedItems = req.items().stream()
                .sorted(Comparator.comparing(ReservationItemRequest::productId)
                        .thenComparing(ReservationItemRequest::binId))
                .toList();

        String resNumber = "RES-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        InventoryReservation reservation = reservationRepo.save(
                new InventoryReservation(resNumber, req.referenceType(), req.referenceId(), req.expiresAt(), actorId));

        List<InventoryReservationItem> savedItems = new ArrayList<>();
        for (ReservationItemRequest line : sortedItems) {
            InventoryBalance balance = balanceRepo.findByProductIdAndBinIdForUpdate(line.productId(), line.binId())
                    .orElseThrow(() -> new InventoryException(HttpStatus.CONFLICT, "INSUFFICIENT_STOCK",
                            "No stock balance found for product " + line.productId() + " in bin " + line.binId()));
            if (!balance.getUnitOfMeasure().equalsIgnoreCase(line.unitOfMeasure().trim())) {
                throw new InventoryException(HttpStatus.UNPROCESSABLE_ENTITY, "UNIT_MISMATCH",
                        "Incompatible unit of measure for product " + line.productId());
            }
            BigDecimal qty = InventoryBalance.scale(line.quantity());
            if (balance.getAvailableQuantity().compareTo(qty) < 0) {
                throw new InventoryException(HttpStatus.CONFLICT, "INSUFFICIENT_AVAILABLE_STOCK",
                        "Insufficient available stock for product " + line.productId() +
                                ". Available=" + balance.getAvailableQuantity() + ", requested=" + qty);
            }

            BigDecimal reservedBefore = balance.getReservedQuantity();
            balance.reserve(qty);
            balanceRepo.save(balance);

            InventoryReservationItem item = itemRepo.save(new InventoryReservationItem(
                    reservation, line.productId(), line.warehouseId(), line.binId(), qty, balance.getUnitOfMeasure()));
            savedItems.add(item);

            // Reservation ledger entry tracks allocation delta on reserved_quantity (does NOT decrement physical on-hand)
            ledgerRepo.save(new StockLedgerEntry(
                    balance.getProductId(), balance.getWarehouseId(), balance.getBinId(),
                    MovementType.RESERVATION, qty, reservedBefore, balance.getReservedQuantity(),
                    balance.getUnitOfMeasure(), "RESERVATION", reservation.getId(),
                    MDC.get(CorrelationIdFilter.MDC_KEY), idempotencyKey,
                    "RESERVE", "Reservation allocation " + resNumber, actorId
            ));
            policyService.evaluateLowStock(balance, actorId);
        }

        outboxService.enqueue(reservation.getId(), InventoryEventEnvelope.STOCK_RESERVED, actorId, Map.of(
                "reservationId", reservation.getId(),
                "reservationNumber", resNumber,
                "referenceType", req.referenceType(),
                "referenceId", req.referenceId()
        ));

        ReservationResponse response = toResponse(reservation, savedItems);
        idempotencyService.saveResult(idempotencyKey, op, hash, HttpStatus.CREATED.value(), response);
        return response;
    }

    @Transactional
    public ReservationResponse release(String reservationId, ReservationActionRequest req, String idempotencyKey, String actorId) {
        return releaseInternal(reservationId, req, idempotencyKey, actorId, ReservationStatus.RELEASED);
    }

    @Transactional
    public ReservationResponse expireReservation(String reservationId, String actorId) {
        return releaseInternal(reservationId, new ReservationActionRequest(null, "EXPIRED", "Scheduled expiry"), null, actorId, ReservationStatus.EXPIRED);
    }

    private ReservationResponse releaseInternal(String reservationId, ReservationActionRequest req,
                                                String idempotencyKey, String actorId, ReservationStatus terminalStatus) {
        InventoryReservation res = reservationRepo.findByIdForUpdate(reservationId)
                .orElseThrow(() -> new InventoryException(HttpStatus.NOT_FOUND, "RESERVATION_NOT_FOUND", "Reservation not found."));
        if (res.getStatus() != ReservationStatus.ACTIVE && res.getStatus() != ReservationStatus.PARTIALLY_CONSUMED) {
            throw new InventoryException(HttpStatus.CONFLICT, "RESERVATION_NOT_ACTIVE",
                    "Reservation is already in terminal status: " + res.getStatus());
        }

        List<InventoryReservationItem> items = itemRepo.findByReservationId(reservationId).stream()
                .sorted(Comparator.comparing(InventoryReservationItem::getProductId)
                        .thenComparing(InventoryReservationItem::getBinId))
                .toList();

        boolean fullRelease = req == null || req.items() == null || req.items().isEmpty();
        if (fullRelease) {
            for (InventoryReservationItem item : items) {
                BigDecimal remaining = item.getRemainingQuantity();
                if (remaining.compareTo(BigDecimal.ZERO) > 0) {
                    applyRelease(res, item, remaining, idempotencyKey, actorId, req == null ? "RELEASE" : req.reasonCode(), req == null ? null : req.notes());
                }
            }
        } else {
            Map<String, InventoryReservationItem> byId = items.stream()
                    .collect(java.util.stream.Collectors.toMap(InventoryReservationItem::getId, i -> i));
            for (ReservationActionItem action : req.items()) {
                InventoryReservationItem item = byId.get(action.reservationItemId());
                if (item == null) {
                    throw new InventoryException(HttpStatus.NOT_FOUND, "RESERVATION_ITEM_NOT_FOUND",
                            "Reservation item not found: " + action.reservationItemId());
                }
                BigDecimal qty = InventoryBalance.scale(action.quantity());
                if (qty.compareTo(item.getRemainingQuantity()) > 0) {
                    throw new InventoryException(HttpStatus.CONFLICT, "EXCEEDS_REMAINING_RESERVED",
                            "Cannot release more than remaining reserved quantity.");
                }
                applyRelease(res, item, qty, idempotencyKey, actorId, req.reasonCode(), req.notes());
            }
        }

        boolean anyRemaining = items.stream().anyMatch(i -> i.getRemainingQuantity().compareTo(BigDecimal.ZERO) > 0);
        if (!anyRemaining) {
            boolean anyConsumed = items.stream().anyMatch(i -> i.getConsumedQuantity().compareTo(BigDecimal.ZERO) > 0);
            res.setStatus(anyConsumed && terminalStatus == ReservationStatus.RELEASED ? ReservationStatus.CONSUMED : terminalStatus);
        }
        reservationRepo.save(res);

        outboxService.enqueue(res.getId(), InventoryEventEnvelope.STOCK_RESERVATION_RELEASED, actorId, Map.of(
                "reservationId", res.getId(),
                "status", res.getStatus().name()
        ));
        return toResponse(res, items);
    }

    private void applyRelease(InventoryReservation res, InventoryReservationItem item, BigDecimal qty,
                              String idempotencyKey, String actorId, String reasonCode, String notes) {
        InventoryBalance balance = balanceRepo.findByProductIdAndBinIdForUpdate(item.getProductId(), item.getBinId())
                .orElseThrow(() -> new InventoryException(HttpStatus.INTERNAL_SERVER_ERROR, "BALANCE_MISSING", "Balance missing for reservation item."));
        BigDecimal before = balance.getReservedQuantity();
        balance.release(qty);
        balanceRepo.save(balance);
        item.addReleased(qty);
        itemRepo.save(item);

        ledgerRepo.save(new StockLedgerEntry(
                item.getProductId(), item.getWarehouseId(), item.getBinId(),
                MovementType.RESERVATION_RELEASE, qty.negate(), before, balance.getReservedQuantity(),
                item.getUnitOfMeasure(), "RESERVATION", res.getId(),
                MDC.get(CorrelationIdFilter.MDC_KEY), idempotencyKey, reasonCode, notes, actorId
        ));
        policyService.evaluateLowStock(balance, actorId);
    }

    @Transactional
    public ReservationResponse consume(String reservationId, ReservationActionRequest req, String idempotencyKey, String actorId) {
        String op = "RESERVATION_CONSUME:" + reservationId;
        String hash = idempotencyService.computeHash(req == null ? Map.of() : req);
        Optional<ReservationResponse> cached = idempotencyService.checkExisting(idempotencyKey, op, hash, ReservationResponse.class);
        if (cached.isPresent()) return cached.get();

        InventoryReservation res = reservationRepo.findByIdForUpdate(reservationId)
                .orElseThrow(() -> new InventoryException(HttpStatus.NOT_FOUND, "RESERVATION_NOT_FOUND", "Reservation not found."));
        if (res.getStatus() != ReservationStatus.ACTIVE && res.getStatus() != ReservationStatus.PARTIALLY_CONSUMED) {
            throw new InventoryException(HttpStatus.CONFLICT, "RESERVATION_NOT_ACTIVE",
                    "Reservation cannot be consumed in status: " + res.getStatus());
        }

        List<InventoryReservationItem> items = itemRepo.findByReservationId(reservationId).stream()
                .sorted(Comparator.comparing(InventoryReservationItem::getProductId)
                        .thenComparing(InventoryReservationItem::getBinId))
                .toList();

        boolean fullConsume = req == null || req.items() == null || req.items().isEmpty();
        if (fullConsume) {
            for (InventoryReservationItem item : items) {
                BigDecimal remaining = item.getRemainingQuantity();
                if (remaining.compareTo(BigDecimal.ZERO) > 0) {
                    applyConsume(res, item, remaining, idempotencyKey, actorId, req == null ? "CONSUME" : req.reasonCode(), req == null ? null : req.notes());
                }
            }
        } else {
            Map<String, InventoryReservationItem> byId = items.stream()
                    .collect(java.util.stream.Collectors.toMap(InventoryReservationItem::getId, i -> i));
            for (ReservationActionItem action : req.items()) {
                InventoryReservationItem item = byId.get(action.reservationItemId());
                if (item == null) {
                    throw new InventoryException(HttpStatus.NOT_FOUND, "RESERVATION_ITEM_NOT_FOUND",
                            "Reservation item not found: " + action.reservationItemId());
                }
                BigDecimal qty = InventoryBalance.scale(action.quantity());
                if (qty.compareTo(item.getRemainingQuantity()) > 0) {
                    throw new InventoryException(HttpStatus.CONFLICT, "EXCEEDS_REMAINING_RESERVED",
                            "Cannot consume more than remaining reserved quantity.");
                }
                applyConsume(res, item, qty, idempotencyKey, actorId, req.reasonCode(), req.notes());
            }
        }

        boolean anyRemaining = items.stream().anyMatch(i -> i.getRemainingQuantity().compareTo(BigDecimal.ZERO) > 0);
        res.setStatus(anyRemaining ? ReservationStatus.PARTIALLY_CONSUMED : ReservationStatus.CONSUMED);
        reservationRepo.save(res);

        outboxService.enqueue(res.getId(), InventoryEventEnvelope.STOCK_RESERVATION_CONSUMED, actorId, Map.of(
                "reservationId", res.getId(),
                "status", res.getStatus().name()
        ));

        ReservationResponse response = toResponse(res, items);
        idempotencyService.saveResult(idempotencyKey, op, hash, HttpStatus.OK.value(), response);
        return response;
    }

    private void applyConsume(InventoryReservation res, InventoryReservationItem item, BigDecimal qty,
                              String idempotencyKey, String actorId, String reasonCode, String notes) {
        InventoryBalance balance = balanceRepo.findByProductIdAndBinIdForUpdate(item.getProductId(), item.getBinId())
                .orElseThrow(() -> new InventoryException(HttpStatus.INTERNAL_SERVER_ERROR, "BALANCE_MISSING", "Balance missing for reservation item."));
        BigDecimal beforeOnHand = balance.getOnHandQuantity();
        balance.consumeReserved(qty);
        balanceRepo.save(balance);
        item.addConsumed(qty);
        itemRepo.save(item);

        ledgerRepo.save(new StockLedgerEntry(
                item.getProductId(), item.getWarehouseId(), item.getBinId(),
                MovementType.RESERVATION_CONSUMPTION, qty.negate(), beforeOnHand, balance.getOnHandQuantity(),
                item.getUnitOfMeasure(), "RESERVATION", res.getId(),
                MDC.get(CorrelationIdFilter.MDC_KEY), idempotencyKey, reasonCode, notes, actorId
        ));
        policyService.evaluateLowStock(balance, actorId);
    }

    @Transactional(readOnly = true)
    public ReservationResponse getById(String id) {
        InventoryReservation res = reservationRepo.findById(id)
                .orElseThrow(() -> new InventoryException(HttpStatus.NOT_FOUND, "RESERVATION_NOT_FOUND", "Reservation not found."));
        return toResponse(res, itemRepo.findByReservationId(id));
    }

    @Transactional(readOnly = true)
    public PagedResponse<ReservationResponse> list(ReservationStatus status, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100), Sort.by("createdAt").descending());
        Page<InventoryReservation> result = (status == null)
                ? reservationRepo.findAll(pageable)
                : reservationRepo.findByStatus(status, pageable);
        List<String> ids = result.getContent().stream().map(InventoryReservation::getId).toList();
        Map<String, List<InventoryReservationItem>> byRes = ids.isEmpty() ? Map.of()
                : itemRepo.findByReservationIdIn(ids).stream()
                .collect(java.util.stream.Collectors.groupingBy(i -> i.getReservation().getId()));

        return new PagedResponse<>(
                result.getContent().stream().map(r -> toResponse(r, byRes.getOrDefault(r.getId(), List.of()))).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(),
                result.getTotalPages(), result.isFirst(), result.isLast()
        );
    }

    private ReservationResponse toResponse(InventoryReservation r, List<InventoryReservationItem> items) {
        List<ReservationItemResponse> itemDtos = items.stream()
                .map(i -> new ReservationItemResponse(
                        i.getId(), i.getProductId(), i.getWarehouseId(), i.getBinId(),
                        i.getRequestedQuantity(), i.getReservedQuantity(), i.getConsumedQuantity(),
                        i.getReleasedQuantity(), i.getRemainingQuantity(), i.getUnitOfMeasure()))
                .toList();
        return new ReservationResponse(
                r.getId(), r.getReservationNumber(), r.getReferenceType(), r.getReferenceId(),
                r.getStatus(), r.getExpiresAt(), r.getCreatedBy(), r.getCreatedAt(), r.getUpdatedAt(), itemDtos
        );
    }
}
