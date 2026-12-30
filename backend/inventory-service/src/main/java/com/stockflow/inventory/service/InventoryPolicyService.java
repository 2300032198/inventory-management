package com.stockflow.inventory.service;

import com.stockflow.inventory.dto.InventoryDtos.PolicyRequest;
import com.stockflow.inventory.dto.InventoryDtos.PolicyResponse;
import com.stockflow.inventory.entity.InventoryBalance;
import com.stockflow.inventory.entity.InventoryPolicy;
import com.stockflow.inventory.event.InventoryEventEnvelope;
import com.stockflow.inventory.event.InventoryEventOutboxService;
import com.stockflow.inventory.exception.InventoryException;
import com.stockflow.inventory.repository.InventoryPolicyRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class InventoryPolicyService {

    private final InventoryPolicyRepository policyRepo;
    private final InventoryEventOutboxService outboxService;

    public InventoryPolicyService(InventoryPolicyRepository policyRepo, InventoryEventOutboxService outboxService) {
        this.policyRepo = policyRepo;
        this.outboxService = outboxService;
    }

    @Transactional(readOnly = true)
    public List<PolicyResponse> listActive() {
        return policyRepo.findByActiveTrue().stream().map(this::toResponse).toList();
    }

    @Transactional
    public PolicyResponse create(PolicyRequest req) {
        InventoryPolicy saved = policyRepo.save(new InventoryPolicy(
                req.productId(), req.warehouseId(), req.binId(),
                req.minimumQuantity(), req.reorderPoint(), req.safetyStock(), req.maximumQuantity()
        ));
        return toResponse(saved);
    }

    @Transactional
    public PolicyResponse update(String id, PolicyRequest req) {
        InventoryPolicy policy = policyRepo.findById(id)
                .orElseThrow(() -> new InventoryException(HttpStatus.NOT_FOUND, "POLICY_NOT_FOUND", "Policy not found: " + id));
        policy.update(req.minimumQuantity(), req.reorderPoint(), req.safetyStock(), req.maximumQuantity(), req.active());
        return toResponse(policyRepo.save(policy));
    }

    /**
     * Evaluates low-stock policy with bin-level precedence over warehouse-level.
     * Emits StockLow event ONLY on threshold transition (avoids alert storms).
     */
    public void evaluateLowStock(InventoryBalance balance, String actorId) {
        Optional<InventoryPolicy> policyOpt = policyRepo
                .findByProductIdAndWarehouseIdAndBinIdAndActiveTrue(balance.getProductId(), balance.getWarehouseId(), balance.getBinId());
        if (policyOpt.isEmpty()) {
            policyOpt = policyRepo.findByProductIdAndWarehouseIdAndBinIdIsNullAndActiveTrue(
                    balance.getProductId(), balance.getWarehouseId());
        }
        if (policyOpt.isEmpty()) {
            return;
        }

        InventoryPolicy policy = policyOpt.get();
        BigDecimal available = balance.getAvailableQuantity();
        boolean belowReorder = available.compareTo(policy.getReorderPoint()) <= 0;

        if (belowReorder && !policy.isLowStockAlertActive()) {
            policy.setLowStockAlertActive(true);
            policyRepo.save(policy);
            outboxService.enqueue(balance.getId(), InventoryEventEnvelope.STOCK_LOW, actorId, Map.of(
                    "productId", balance.getProductId(),
                    "warehouseId", balance.getWarehouseId(),
                    "binId", balance.getBinId(),
                    "availableQuantity", available,
                    "reorderPoint", policy.getReorderPoint(),
                    "minimumQuantity", policy.getMinimumQuantity()
            ));
        } else if (!belowReorder && policy.isLowStockAlertActive()) {
            policy.setLowStockAlertActive(false);
            policyRepo.save(policy);
        }
    }

    private PolicyResponse toResponse(InventoryPolicy p) {
        return new PolicyResponse(
                p.getId(), p.getProductId(), p.getWarehouseId(), p.getBinId(),
                p.getMinimumQuantity(), p.getReorderPoint(), p.getSafetyStock(), p.getMaximumQuantity(),
                p.isLowStockAlertActive(), p.isActive(), p.getCreatedAt(), p.getUpdatedAt()
        );
    }
}
