package com.stockflow.inventory.service;

import com.stockflow.inventory.dto.InventoryDtos.StockAdjustmentRequest;
import com.stockflow.inventory.dto.InventoryDtos.StockBalanceResponse;
import com.stockflow.inventory.dto.InventoryDtos.StockIssueRequest;
import com.stockflow.inventory.dto.InventoryDtos.StockLedgerResponse;
import com.stockflow.inventory.dto.InventoryDtos.StockReceiptRequest;
import com.stockflow.inventory.dto.PagedResponse;
import com.stockflow.inventory.entity.InventoryBalance;
import com.stockflow.inventory.entity.MovementType;
import com.stockflow.inventory.entity.StockLedgerEntry;
import com.stockflow.inventory.event.InventoryEventEnvelope;
import com.stockflow.inventory.event.InventoryEventOutboxService;
import com.stockflow.inventory.exception.InventoryException;
import com.stockflow.inventory.repository.InventoryBalanceRepository;
import com.stockflow.inventory.repository.StockLedgerRepository;
import com.stockflow.inventory.security.CorrelationIdFilter;
import jakarta.persistence.criteria.Predicate;
import org.slf4j.MDC;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class InventoryCoreService {

    private final InventoryBalanceRepository balanceRepo;
    private final StockLedgerRepository ledgerRepo;
    private final InventoryEventOutboxService outboxService;
    private final InventoryPolicyService policyService;
    private final IdempotencyService idempotencyService;
    private final ExternalReferenceClient externalRefClient;

    public InventoryCoreService(
            InventoryBalanceRepository balanceRepo,
            StockLedgerRepository ledgerRepo,
            InventoryEventOutboxService outboxService,
            InventoryPolicyService policyService,
            IdempotencyService idempotencyService,
            ExternalReferenceClient externalRefClient
    ) {
        this.balanceRepo = balanceRepo;
        this.ledgerRepo = ledgerRepo;
        this.outboxService = outboxService;
        this.policyService = policyService;
        this.idempotencyService = idempotencyService;
        this.externalRefClient = externalRefClient;
    }

    /**
     * External HTTP validations occur BEFORE entering the locked DB transaction.
     */
    public StockBalanceResponse receiveWithExternalCheck(StockReceiptRequest req, String idempotencyKey, String actorId, String authHeader) {
        externalRefClient.validateProduct(req.productId(), authHeader);
        externalRefClient.validateWarehouse(req.warehouseId(), authHeader);
        return receive(req, idempotencyKey, actorId);
    }

    @Transactional
    public StockBalanceResponse receive(StockReceiptRequest req, String idempotencyKey, String actorId) {
        String op = "RECEIPT";
        String hash = idempotencyService.computeHash(req);
        Optional<StockBalanceResponse> cached = idempotencyService.checkExisting(idempotencyKey, op, hash, StockBalanceResponse.class);
        if (cached.isPresent()) {
            return cached.get();
        }

        InventoryBalance balance = getOrCreateForUpdate(req.productId(), req.warehouseId(), req.binId(), req.unitOfMeasure());
        assertUnitCompatible(balance, req.unitOfMeasure());

        BigDecimal qty = InventoryBalance.scale(req.quantity());
        BigDecimal before = balance.getOnHandQuantity();
        balance.increaseOnHand(qty);
        BigDecimal after = balance.getOnHandQuantity();
        InventoryBalance saved = balanceRepo.save(balance);

        MovementType type = req.openingBalance() ? MovementType.OPENING_BALANCE : MovementType.RECEIPT;
        ledgerRepo.save(new StockLedgerEntry(
                saved.getProductId(), saved.getWarehouseId(), saved.getBinId(), type,
                qty, before, after, saved.getUnitOfMeasure(),
                req.referenceType(), req.referenceId(),
                MDC.get(CorrelationIdFilter.MDC_KEY), idempotencyKey,
                req.reasonCode(), req.notes(), actorId
        ));

        outboxService.enqueue(saved.getId(), InventoryEventEnvelope.STOCK_RECEIVED, actorId, Map.of(
                "productId", saved.getProductId(),
                "warehouseId", saved.getWarehouseId(),
                "binId", saved.getBinId(),
                "quantity", qty,
                "onHandQuantity", after,
                "unitOfMeasure", saved.getUnitOfMeasure(),
                "movementType", type.name()
        ));
        policyService.evaluateLowStock(saved, actorId);

        StockBalanceResponse response = toBalanceResponse(saved);
        idempotencyService.saveResult(idempotencyKey, op, hash, HttpStatus.CREATED.value(), response);
        return response;
    }

    @Transactional
    public StockBalanceResponse issue(StockIssueRequest req, String idempotencyKey, String actorId) {
        String op = "ISSUE";
        String hash = idempotencyService.computeHash(req);
        Optional<StockBalanceResponse> cached = idempotencyService.checkExisting(idempotencyKey, op, hash, StockBalanceResponse.class);
        if (cached.isPresent()) {
            return cached.get();
        }

        InventoryBalance balance = balanceRepo.findByProductIdAndBinIdForUpdate(req.productId(), req.binId())
                .orElseThrow(() -> new InventoryException(HttpStatus.CONFLICT, "INSUFFICIENT_STOCK",
                        "No stock balance found for product and bin."));
        assertUnitCompatible(balance, req.unitOfMeasure());

        BigDecimal qty = InventoryBalance.scale(req.quantity());
        if (balance.getAvailableQuantity().compareTo(qty) < 0) {
            throw new InventoryException(HttpStatus.CONFLICT, "INSUFFICIENT_AVAILABLE_STOCK",
                    "Insufficient available stock. Available=" + balance.getAvailableQuantity() + ", requested=" + qty);
        }

        BigDecimal before = balance.getOnHandQuantity();
        balance.decreaseOnHand(qty);
        BigDecimal after = balance.getOnHandQuantity();
        InventoryBalance saved = balanceRepo.save(balance);

        ledgerRepo.save(new StockLedgerEntry(
                saved.getProductId(), saved.getWarehouseId(), saved.getBinId(), MovementType.ISSUE,
                qty.negate(), before, after, saved.getUnitOfMeasure(),
                req.referenceType(), req.referenceId(),
                MDC.get(CorrelationIdFilter.MDC_KEY), idempotencyKey,
                req.reasonCode(), req.notes(), actorId
        ));

        outboxService.enqueue(saved.getId(), InventoryEventEnvelope.STOCK_ISSUED, actorId, Map.of(
                "productId", saved.getProductId(),
                "warehouseId", saved.getWarehouseId(),
                "binId", saved.getBinId(),
                "quantity", qty,
                "onHandQuantity", after,
                "unitOfMeasure", saved.getUnitOfMeasure()
        ));
        policyService.evaluateLowStock(saved, actorId);

        StockBalanceResponse response = toBalanceResponse(saved);
        idempotencyService.saveResult(idempotencyKey, op, hash, HttpStatus.OK.value(), response);
        return response;
    }

    @Transactional
    public StockBalanceResponse adjust(StockAdjustmentRequest req, String idempotencyKey, String actorId) {
        if (req.quantityDelta().compareTo(BigDecimal.ZERO) == 0) {
            throw new InventoryException(HttpStatus.BAD_REQUEST, "INVALID_ADJUSTMENT_DELTA",
                    "Adjustment quantity delta must be non-zero.");
        }
        String op = "ADJUSTMENT";
        String hash = idempotencyService.computeHash(req);
        Optional<StockBalanceResponse> cached = idempotencyService.checkExisting(idempotencyKey, op, hash, StockBalanceResponse.class);
        if (cached.isPresent()) {
            return cached.get();
        }

        InventoryBalance balance = getOrCreateForUpdate(req.productId(), req.warehouseId(), req.binId(), req.unitOfMeasure());
        assertUnitCompatible(balance, req.unitOfMeasure());

        BigDecimal delta = InventoryBalance.scale(req.quantityDelta());
        BigDecimal before = balance.getOnHandQuantity();
        MovementType type;
        if (delta.compareTo(BigDecimal.ZERO) > 0) {
            balance.increaseOnHand(delta);
            type = MovementType.ADJUSTMENT_INCREASE;
        } else {
            BigDecimal decrease = delta.abs();
            if (balance.getAvailableQuantity().compareTo(decrease) < 0) {
                throw new InventoryException(HttpStatus.CONFLICT, "INSUFFICIENT_AVAILABLE_STOCK",
                        "Adjustment would violate available/reserved stock constraints.");
            }
            balance.decreaseOnHand(decrease);
            type = MovementType.ADJUSTMENT_DECREASE;
        }
        BigDecimal after = balance.getOnHandQuantity();
        InventoryBalance saved = balanceRepo.save(balance);

        ledgerRepo.save(new StockLedgerEntry(
                saved.getProductId(), saved.getWarehouseId(), saved.getBinId(), type,
                delta, before, after, saved.getUnitOfMeasure(),
                "ADJUSTMENT", null,
                MDC.get(CorrelationIdFilter.MDC_KEY), idempotencyKey,
                req.reasonCode(), req.notes(), actorId
        ));

        outboxService.enqueue(saved.getId(), InventoryEventEnvelope.STOCK_ADJUSTED, actorId, Map.of(
                "productId", saved.getProductId(),
                "warehouseId", saved.getWarehouseId(),
                "binId", saved.getBinId(),
                "quantityDelta", delta,
                "reasonCode", req.reasonCode(),
                "onHandQuantity", after
        ));
        policyService.evaluateLowStock(saved, actorId);

        StockBalanceResponse response = toBalanceResponse(saved);
        idempotencyService.saveResult(idempotencyKey, op, hash, HttpStatus.OK.value(), response);
        return response;
    }

    public InventoryBalance getOrCreateForUpdate(String productId, String warehouseId, String binId, String unitOfMeasure) {
        Optional<InventoryBalance> existing = balanceRepo.findByProductIdAndBinIdForUpdate(productId, binId);
        if (existing.isPresent()) {
            return existing.get();
        }
        InventoryBalance created = new InventoryBalance(productId, warehouseId, binId, unitOfMeasure);
        return balanceRepo.saveAndFlush(created);
    }

    public void assertUnitCompatible(InventoryBalance balance, String requestedUom) {
        if (!balance.getUnitOfMeasure().equalsIgnoreCase(requestedUom.trim())) {
            throw new InventoryException(HttpStatus.UNPROCESSABLE_ENTITY, "UNIT_MISMATCH",
                    "Incompatible unit of measure. Balance uses " + balance.getUnitOfMeasure() + ", requested " + requestedUom);
        }
    }

    // ---- Queries ----

    @Transactional(readOnly = true)
    public PagedResponse<StockBalanceResponse> listBalances(String productId, String warehouseId, String binId, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100), Sort.by("updatedAt").descending());
        Specification<InventoryBalance> spec = (root, q, cb) -> {
            List<Predicate> preds = new ArrayList<>();
            if (productId != null && !productId.isBlank()) preds.add(cb.equal(root.get("productId"), productId.trim()));
            if (warehouseId != null && !warehouseId.isBlank()) preds.add(cb.equal(root.get("warehouseId"), warehouseId.trim()));
            if (binId != null && !binId.isBlank()) preds.add(cb.equal(root.get("binId"), binId.trim()));
            return cb.and(preds.toArray(new Predicate[0]));
        };
        Page<InventoryBalance> result = balanceRepo.findAll(spec, pageable);
        return new PagedResponse<>(
                result.getContent().stream().map(this::toBalanceResponse).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(),
                result.getTotalPages(), result.isFirst(), result.isLast()
        );
    }

    @Transactional(readOnly = true)
    public StockBalanceResponse getBalanceById(String id) {
        return balanceRepo.findById(id).map(this::toBalanceResponse)
                .orElseThrow(() -> new InventoryException(HttpStatus.NOT_FOUND, "BALANCE_NOT_FOUND", "Stock balance not found: " + id));
    }

    @Transactional(readOnly = true)
    public PagedResponse<StockLedgerResponse> queryLedger(
            String productId, String warehouseId, String binId, String referenceId,
            Instant from, Instant to, int page, int size
    ) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100), Sort.by("occurredAt").descending());
        Specification<StockLedgerEntry> spec = (root, q, cb) -> {
            List<Predicate> preds = new ArrayList<>();
            if (productId != null && !productId.isBlank()) preds.add(cb.equal(root.get("productId"), productId.trim()));
            if (warehouseId != null && !warehouseId.isBlank()) preds.add(cb.equal(root.get("warehouseId"), warehouseId.trim()));
            if (binId != null && !binId.isBlank()) preds.add(cb.equal(root.get("binId"), binId.trim()));
            if (referenceId != null && !referenceId.isBlank()) preds.add(cb.equal(root.get("referenceId"), referenceId.trim()));
            if (from != null) preds.add(cb.greaterThanOrEqualTo(root.get("occurredAt"), from));
            if (to != null) preds.add(cb.lessThanOrEqualTo(root.get("occurredAt"), to));
            return cb.and(preds.toArray(new Predicate[0]));
        };
        Page<StockLedgerEntry> result = ledgerRepo.findAll(spec, pageable);
        return new PagedResponse<>(
                result.getContent().stream().map(this::toLedgerResponse).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(),
                result.getTotalPages(), result.isFirst(), result.isLast()
        );
    }

    @Transactional(readOnly = true)
    public StockLedgerResponse getLedgerByMovementId(String movementId) {
        return ledgerRepo.findByMovementId(movementId).map(this::toLedgerResponse)
                .orElseThrow(() -> new InventoryException(HttpStatus.NOT_FOUND, "MOVEMENT_NOT_FOUND", "Movement not found: " + movementId));
    }

    public StockBalanceResponse toBalanceResponse(InventoryBalance b) {
        return new StockBalanceResponse(
                b.getId(), b.getProductId(), b.getWarehouseId(), b.getBinId(), b.getUnitOfMeasure(),
                b.getOnHandQuantity(), b.getReservedQuantity(), b.getAvailableQuantity(),
                b.getVersion(), b.getUpdatedAt()
        );
    }

    private StockLedgerResponse toLedgerResponse(StockLedgerEntry e) {
        return new StockLedgerResponse(
                e.getId(), e.getMovementId(), e.getProductId(), e.getWarehouseId(), e.getBinId(),
                e.getMovementType(), e.getQuantityDelta(), e.getQuantityBefore(), e.getQuantityAfter(),
                e.getUnitOfMeasure(), e.getReferenceType(), e.getReferenceId(),
                e.getCorrelationId(), e.getIdempotencyKey(), e.getReasonCode(), e.getNotes(),
                e.getActorId(), e.getOccurredAt()
        );
    }
}
