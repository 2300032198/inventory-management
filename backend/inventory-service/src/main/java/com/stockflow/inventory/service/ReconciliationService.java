package com.stockflow.inventory.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stockflow.inventory.dto.InventoryDtos.ReconciliationRequest;
import com.stockflow.inventory.dto.InventoryDtos.ReconciliationResponse;
import com.stockflow.inventory.dto.PagedResponse;
import com.stockflow.inventory.entity.InventoryBalance;
import com.stockflow.inventory.entity.InventoryReconciliation;
import com.stockflow.inventory.entity.MovementType;
import com.stockflow.inventory.entity.StockLedgerEntry;
import com.stockflow.inventory.event.InventoryEventEnvelope;
import com.stockflow.inventory.event.InventoryEventOutboxService;
import com.stockflow.inventory.exception.InventoryException;
import com.stockflow.inventory.repository.InventoryBalanceRepository;
import com.stockflow.inventory.repository.InventoryReconciliationRepository;
import com.stockflow.inventory.repository.StockLedgerRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Read-only audit reconciliation comparing ledger-derived on-hand and reserved quantities
 * against stored inventory_balances projections. Never silently overwrites balances.
 */
@Service
public class ReconciliationService {

    private final InventoryBalanceRepository balanceRepo;
    private final StockLedgerRepository ledgerRepo;
    private final InventoryReconciliationRepository reconRepo;
    private final InventoryEventOutboxService outboxService;
    private final ObjectMapper objectMapper;

    public ReconciliationService(
            InventoryBalanceRepository balanceRepo,
            StockLedgerRepository ledgerRepo,
            InventoryReconciliationRepository reconRepo,
            InventoryEventOutboxService outboxService,
            ObjectMapper objectMapper
    ) {
        this.balanceRepo = balanceRepo;
        this.ledgerRepo = ledgerRepo;
        this.reconRepo = reconRepo;
        this.outboxService = outboxService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public ReconciliationResponse run(ReconciliationRequest req, String actorId) {
        String scope = req.scope().trim().toUpperCase();
        InventoryReconciliation recon = new InventoryReconciliation(scope, req.scopeId(), actorId);

        List<InventoryBalance> balances = switch (scope) {
            case "PRODUCT" -> balanceRepo.findByProductId(req.scopeId());
            case "WAREHOUSE" -> balanceRepo.findByWarehouseId(req.scopeId());
            case "BIN" -> balanceRepo.findByBinId(req.scopeId());
            default -> balanceRepo.findAll();
        };

        List<Map<String, Object>> mismatches = new ArrayList<>();
        for (InventoryBalance b : balances) {
            List<StockLedgerEntry> entries = ledgerRepo.findByProductIdAndBinIdOrderByOccurredAtAsc(b.getProductId(), b.getBinId());
            BigDecimal derivedOnHand = InventoryBalance.scale(BigDecimal.ZERO);
            BigDecimal derivedReserved = InventoryBalance.scale(BigDecimal.ZERO);

            for (StockLedgerEntry e : entries) {
                MovementType t = e.getMovementType();
                if (t == MovementType.RESERVATION || t == MovementType.RESERVATION_RELEASE) {
                    derivedReserved = InventoryBalance.scale(derivedReserved.add(e.getQuantityDelta()));
                } else if (t == MovementType.RESERVATION_CONSUMPTION) {
                    derivedOnHand = InventoryBalance.scale(derivedOnHand.add(e.getQuantityDelta()));
                    derivedReserved = InventoryBalance.scale(derivedReserved.add(e.getQuantityDelta()));
                } else {
                    derivedOnHand = InventoryBalance.scale(derivedOnHand.add(e.getQuantityDelta()));
                }
            }

            if (derivedOnHand.compareTo(b.getOnHandQuantity()) != 0
                    || derivedReserved.compareTo(b.getReservedQuantity()) != 0) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("balanceId", b.getId());
                m.put("productId", b.getProductId());
                m.put("binId", b.getBinId());
                m.put("storedOnHand", b.getOnHandQuantity());
                m.put("ledgerOnHand", derivedOnHand);
                m.put("storedReserved", b.getReservedQuantity());
                m.put("ledgerReserved", derivedReserved);
                mismatches.add(m);
            }
        }

        String detailsJson;
        try {
            detailsJson = objectMapper.writeValueAsString(Map.of(
                    "checkedBalances", balances.size(),
                    "mismatches", mismatches
            ));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize reconciliation details", ex);
        }

        recon.complete(mismatches.size(), detailsJson);
        InventoryReconciliation saved = reconRepo.save(recon);
        outboxService.enqueue(saved.getId(), InventoryEventEnvelope.STOCK_RECONCILED, actorId, Map.of(
                "reconciliationId", saved.getId(),
                "scope", saved.getScope(),
                "status", saved.getStatus(),
                "mismatchCount", saved.getMismatchCount()
        ));
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public ReconciliationResponse getById(String id) {
        return reconRepo.findById(id).map(this::toResponse)
                .orElseThrow(() -> new InventoryException(HttpStatus.NOT_FOUND, "RECONCILIATION_NOT_FOUND", "Reconciliation not found."));
    }

    @Transactional(readOnly = true)
    public PagedResponse<ReconciliationResponse> list(int page, int size) {
        Page<InventoryReconciliation> result = reconRepo.findAllByOrderByStartedAtDesc(
                PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100)));
        return new PagedResponse<>(
                result.getContent().stream().map(this::toResponse).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(),
                result.getTotalPages(), result.isFirst(), result.isLast()
        );
    }

    private ReconciliationResponse toResponse(InventoryReconciliation r) {
        return new ReconciliationResponse(
                r.getId(), r.getScope(), r.getScopeId(), r.getStatus(), r.getMismatchCount(),
                r.getDetailsJson(), r.getInitiatedBy(), r.getStartedAt(), r.getCompletedAt()
        );
    }
}
