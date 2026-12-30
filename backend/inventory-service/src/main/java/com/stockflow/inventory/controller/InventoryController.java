package com.stockflow.inventory.controller;

import com.stockflow.inventory.dto.InventoryDtos.CreateReservationRequest;
import com.stockflow.inventory.dto.InventoryDtos.CreateTransferRequest;
import com.stockflow.inventory.dto.InventoryDtos.PolicyRequest;
import com.stockflow.inventory.dto.InventoryDtos.PolicyResponse;
import com.stockflow.inventory.dto.InventoryDtos.ReceiveTransferRequest;
import com.stockflow.inventory.dto.InventoryDtos.ReconciliationRequest;
import com.stockflow.inventory.dto.InventoryDtos.ReconciliationResponse;
import com.stockflow.inventory.dto.InventoryDtos.ReservationActionRequest;
import com.stockflow.inventory.dto.InventoryDtos.ReservationResponse;
import com.stockflow.inventory.dto.InventoryDtos.StockAdjustmentRequest;
import com.stockflow.inventory.dto.InventoryDtos.StockBalanceResponse;
import com.stockflow.inventory.dto.InventoryDtos.StockIssueRequest;
import com.stockflow.inventory.dto.InventoryDtos.StockLedgerResponse;
import com.stockflow.inventory.dto.InventoryDtos.StockReceiptRequest;
import com.stockflow.inventory.dto.InventoryDtos.TransferResponse;
import com.stockflow.inventory.dto.PagedResponse;
import com.stockflow.inventory.entity.ReservationStatus;
import com.stockflow.inventory.entity.TransferStatus;
import com.stockflow.inventory.security.StockFlowPrincipal;
import com.stockflow.inventory.service.InventoryCoreService;
import com.stockflow.inventory.service.InventoryPolicyService;
import com.stockflow.inventory.service.ReconciliationService;
import com.stockflow.inventory.service.ReservationService;
import com.stockflow.inventory.service.TransferService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/inventory")
public class InventoryController {

    private final InventoryCoreService coreService;
    private final ReservationService reservationService;
    private final TransferService transferService;
    private final ReconciliationService reconciliationService;
    private final InventoryPolicyService policyService;
    private final com.stockflow.inventory.service.ExternalReferenceClient externalReferenceClient;

    public InventoryController(
            InventoryCoreService coreService,
            ReservationService reservationService,
            TransferService transferService,
            ReconciliationService reconciliationService,
            InventoryPolicyService policyService,
            com.stockflow.inventory.service.ExternalReferenceClient externalReferenceClient
    ) {
        this.coreService = coreService;
        this.reservationService = reservationService;
        this.transferService = transferService;
        this.reconciliationService = reconciliationService;
        this.policyService = policyService;
        this.externalReferenceClient = externalReferenceClient;
    }

    // ---- Balances ----
    @GetMapping("/balances")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('INVENTORY_VIEW')")
    public ResponseEntity<PagedResponse<StockBalanceResponse>> listBalances(
            @RequestParam(required = false) String productId,
            @RequestParam(required = false) String warehouseId,
            @RequestParam(required = false) String binId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(coreService.listBalances(productId, warehouseId, binId, page, size));
    }

    @GetMapping("/balances/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('INVENTORY_VIEW')")
    public ResponseEntity<StockBalanceResponse> getBalance(@PathVariable String id) {
        return ResponseEntity.ok(coreService.getBalanceById(id));
    }

    @GetMapping("/products/{productId}/balances")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('INVENTORY_VIEW')")
    public ResponseEntity<PagedResponse<StockBalanceResponse>> balancesByProduct(
            @PathVariable String productId, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(coreService.listBalances(productId, null, null, page, size));
    }

    @GetMapping("/warehouses/{warehouseId}/balances")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('INVENTORY_VIEW')")
    public ResponseEntity<PagedResponse<StockBalanceResponse>> balancesByWarehouse(
            @PathVariable String warehouseId, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(coreService.listBalances(null, warehouseId, null, page, size));
    }

    @GetMapping("/bins/{binId}/balances")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('INVENTORY_VIEW')")
    public ResponseEntity<PagedResponse<StockBalanceResponse>> balancesByBin(
            @PathVariable String binId, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(coreService.listBalances(null, null, binId, page, size));
    }

    // ---- Stock Operations ----
    @PostMapping("/receipts")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('INVENTORY_RECEIVE')")
    public ResponseEntity<StockBalanceResponse> receive(
            @Valid @RequestBody StockReceiptRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
            @AuthenticationPrincipal StockFlowPrincipal principal
    ) {
        // Validate external references BEFORE entering the locked DB transaction
        externalReferenceClient.validateProduct(request.productId(), authHeader);
        externalReferenceClient.validateWarehouse(request.warehouseId(), authHeader);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(coreService.receive(request, idempotencyKey, principal.userId()));
    }

    @PostMapping("/issues")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('INVENTORY_ISSUE')")
    public ResponseEntity<StockBalanceResponse> issue(
            @Valid @RequestBody StockIssueRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @AuthenticationPrincipal StockFlowPrincipal principal
    ) {
        return ResponseEntity.ok(coreService.issue(request, idempotencyKey, principal.userId()));
    }

    @PostMapping("/adjustments")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('INVENTORY_ADJUST')")
    public ResponseEntity<StockBalanceResponse> adjust(
            @Valid @RequestBody StockAdjustmentRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @AuthenticationPrincipal StockFlowPrincipal principal
    ) {
        return ResponseEntity.ok(coreService.adjust(request, idempotencyKey, principal.userId()));
    }

    // ---- Ledger ----
    @GetMapping("/ledger")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('INVENTORY_VIEW')")
    public ResponseEntity<PagedResponse<StockLedgerResponse>> ledger(
            @RequestParam(required = false) String productId,
            @RequestParam(required = false) String warehouseId,
            @RequestParam(required = false) String binId,
            @RequestParam(required = false) String referenceId,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(coreService.queryLedger(productId, warehouseId, binId, referenceId, from, to, page, size));
    }

    @GetMapping("/ledger/{movementId}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('INVENTORY_VIEW')")
    public ResponseEntity<StockLedgerResponse> getMovement(@PathVariable String movementId) {
        return ResponseEntity.ok(coreService.getLedgerByMovementId(movementId));
    }

    // ---- Reservations ----
    @PostMapping("/reservations")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('INVENTORY_RESERVE')")
    public ResponseEntity<ReservationResponse> createReservation(
            @Valid @RequestBody CreateReservationRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @AuthenticationPrincipal StockFlowPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reservationService.create(request, idempotencyKey, principal.userId()));
    }

    @GetMapping("/reservations")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('INVENTORY_VIEW')")
    public ResponseEntity<PagedResponse<ReservationResponse>> listReservations(
            @RequestParam(required = false) ReservationStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(reservationService.list(status, page, size));
    }

    @GetMapping("/reservations/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('INVENTORY_VIEW')")
    public ResponseEntity<ReservationResponse> getReservation(@PathVariable String id) {
        return ResponseEntity.ok(reservationService.getById(id));
    }

    @PostMapping("/reservations/{id}/release")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('INVENTORY_RELEASE')")
    public ResponseEntity<ReservationResponse> releaseReservation(
            @PathVariable String id,
            @RequestBody(required = false) ReservationActionRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @AuthenticationPrincipal StockFlowPrincipal principal
    ) {
        return ResponseEntity.ok(reservationService.release(id, request, idempotencyKey, principal.userId()));
    }

    @PostMapping("/reservations/{id}/consume")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('INVENTORY_CONSUME')")
    public ResponseEntity<ReservationResponse> consumeReservation(
            @PathVariable String id,
            @RequestBody(required = false) ReservationActionRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @AuthenticationPrincipal StockFlowPrincipal principal
    ) {
        return ResponseEntity.ok(reservationService.consume(id, request, idempotencyKey, principal.userId()));
    }

    // ---- Transfers ----
    @PostMapping("/transfers")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('INVENTORY_TRANSFER_CREATE')")
    public ResponseEntity<TransferResponse> createTransfer(
            @Valid @RequestBody CreateTransferRequest request,
            @AuthenticationPrincipal StockFlowPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(transferService.create(request, principal.userId()));
    }

    @GetMapping("/transfers")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('INVENTORY_TRANSFER_VIEW')")
    public ResponseEntity<PagedResponse<TransferResponse>> listTransfers(
            @RequestParam(required = false) TransferStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(transferService.list(status, page, size));
    }

    @GetMapping("/transfers/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('INVENTORY_TRANSFER_VIEW')")
    public ResponseEntity<TransferResponse> getTransfer(@PathVariable String id) {
        return ResponseEntity.ok(transferService.getById(id));
    }

    @PostMapping("/transfers/{id}/request")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('INVENTORY_TRANSFER_CREATE')")
    public ResponseEntity<TransferResponse> requestTransfer(@PathVariable String id, @AuthenticationPrincipal StockFlowPrincipal principal) {
        return ResponseEntity.ok(transferService.request(id, principal.userId()));
    }

    @PostMapping("/transfers/{id}/approve")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('INVENTORY_TRANSFER_APPROVE')")
    public ResponseEntity<TransferResponse> approveTransfer(@PathVariable String id, @AuthenticationPrincipal StockFlowPrincipal principal) {
        return ResponseEntity.ok(transferService.approve(id, principal.userId()));
    }

    @PostMapping("/transfers/{id}/dispatch")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('INVENTORY_TRANSFER_DISPATCH')")
    public ResponseEntity<TransferResponse> dispatchTransfer(
            @PathVariable String id,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @AuthenticationPrincipal StockFlowPrincipal principal
    ) {
        return ResponseEntity.ok(transferService.dispatch(id, idempotencyKey, principal.userId()));
    }

    @PostMapping("/transfers/{id}/receive")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('INVENTORY_TRANSFER_RECEIVE')")
    public ResponseEntity<TransferResponse> receiveTransfer(
            @PathVariable String id,
            @Valid @RequestBody ReceiveTransferRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @AuthenticationPrincipal StockFlowPrincipal principal
    ) {
        return ResponseEntity.ok(transferService.receive(id, request, idempotencyKey, principal.userId()));
    }

    @PostMapping("/transfers/{id}/cancel")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('INVENTORY_TRANSFER_CREATE')")
    public ResponseEntity<TransferResponse> cancelTransfer(@PathVariable String id, @AuthenticationPrincipal StockFlowPrincipal principal) {
        return ResponseEntity.ok(transferService.cancel(id, principal.userId()));
    }

    // ---- Reconciliation ----
    @PostMapping("/reconciliation")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('INVENTORY_RECONCILE')")
    public ResponseEntity<ReconciliationResponse> runReconciliation(
            @Valid @RequestBody ReconciliationRequest request,
            @AuthenticationPrincipal StockFlowPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reconciliationService.run(request, principal.userId()));
    }

    @GetMapping("/reconciliation")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('INVENTORY_RECONCILE')")
    public ResponseEntity<PagedResponse<ReconciliationResponse>> listReconciliations(
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(reconciliationService.list(page, size));
    }

    @GetMapping("/reconciliation/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('INVENTORY_RECONCILE')")
    public ResponseEntity<ReconciliationResponse> getReconciliation(@PathVariable String id) {
        return ResponseEntity.ok(reconciliationService.getById(id));
    }

    // ---- Low-Stock Policies ----
    @GetMapping("/policies")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('INVENTORY_VIEW')")
    public ResponseEntity<List<PolicyResponse>> listPolicies() {
        return ResponseEntity.ok(policyService.listActive());
    }

    @PostMapping("/policies")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('INVENTORY_RECONCILE')")
    public ResponseEntity<PolicyResponse> createPolicy(@Valid @RequestBody PolicyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(policyService.create(request));
    }

    @PutMapping("/policies/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('INVENTORY_RECONCILE')")
    public ResponseEntity<PolicyResponse> updatePolicy(@PathVariable String id, @Valid @RequestBody PolicyRequest request) {
        return ResponseEntity.ok(policyService.update(id, request));
    }
}
