package com.stockflow.procurement.controller;

import com.stockflow.procurement.dto.PagedResponse;
import com.stockflow.procurement.dto.ProcurementDtos.ApprovalActionRequest;
import com.stockflow.procurement.dto.ProcurementDtos.CancelOrderRequest;
import com.stockflow.procurement.dto.ProcurementDtos.CreateGrnRequest;
import com.stockflow.procurement.dto.ProcurementDtos.CreatePurchaseOrderRequest;
import com.stockflow.procurement.dto.ProcurementDtos.CreateRequisitionRequest;
import com.stockflow.procurement.dto.ProcurementDtos.GrnDecisionRequest;
import com.stockflow.procurement.dto.ProcurementDtos.GrnResponse;
import com.stockflow.procurement.dto.ProcurementDtos.ProcurementSummaryResponse;
import com.stockflow.procurement.dto.ProcurementDtos.PurchaseOrderItemRequest;
import com.stockflow.procurement.dto.ProcurementDtos.PurchaseOrderResponse;
import com.stockflow.procurement.dto.ProcurementDtos.RequisitionResponse;
import com.stockflow.procurement.dto.ProcurementDtos.UpdatePurchaseOrderRequest;
import com.stockflow.procurement.entity.GrnStatus;
import com.stockflow.procurement.entity.PurchaseOrderStatus;
import com.stockflow.procurement.entity.RequisitionStatus;
import com.stockflow.procurement.security.StockFlowPrincipal;
import com.stockflow.procurement.service.ExternalProcurementClient;
import com.stockflow.procurement.service.GrnService;
import com.stockflow.procurement.service.ProcurementAnalyticsService;
import com.stockflow.procurement.service.PurchaseOrderService;
import com.stockflow.procurement.service.RequisitionService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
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

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/procurement")
public class ProcurementController {

    private final RequisitionService requisitionService;
    private final PurchaseOrderService poService;
    private final GrnService grnService;
    private final ProcurementAnalyticsService analyticsService;
    private final ExternalProcurementClient externalClient;

    public ProcurementController(RequisitionService requisitionService,
                                 PurchaseOrderService poService,
                                 GrnService grnService,
                                 ProcurementAnalyticsService analyticsService,
                                 ExternalProcurementClient externalClient) {
        this.requisitionService = requisitionService;
        this.poService = poService;
        this.grnService = grnService;
        this.analyticsService = analyticsService;
        this.externalClient = externalClient;
    }

    // ── Summary / Analytics ───────────────────────────────────────────────────
    @GetMapping("/summary")
    @PreAuthorize("hasAuthority('PROCUREMENT_PO_VIEW') or hasAuthority('PROCUREMENT_REPORT_VIEW')")
    public ProcurementSummaryResponse summary() {
        return poService.summary();
    }

    @GetMapping("/analytics")
    @PreAuthorize("hasAuthority('PROCUREMENT_REPORT_VIEW') or hasAuthority('PROCUREMENT_PO_VIEW')")
    public ProcurementAnalyticsService.ProcurementAnalyticsResponse analytics() {
        return analyticsService.compute();
    }

    // ── Requisitions ──────────────────────────────────────────────────────────
    @PostMapping("/requisitions")
    @PreAuthorize("hasAuthority('PROCUREMENT_REQUISITION_CREATE')")
    public ResponseEntity<RequisitionResponse> createRequisition(
            @Valid @RequestBody CreateRequisitionRequest req,
            @AuthenticationPrincipal StockFlowPrincipal principal,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        if (req.warehouseId() != null && !req.warehouseId().isBlank()) {
            externalClient.validateWarehouse(req.warehouseId(), authHeader);
        }
        req.items().forEach(i -> {
            externalClient.validateProduct(i.productId(), authHeader);
            if (i.supplierId() != null && !i.supplierId().isBlank()) {
                externalClient.validateSupplier(i.supplierId(), authHeader);
            }
        });
        return ResponseEntity.status(HttpStatus.CREATED).body(requisitionService.create(req, principal.userId()));
    }

    @PostMapping("/requisitions/{id}/submit")
    @PreAuthorize("hasAuthority('PROCUREMENT_REQUISITION_SUBMIT')")
    public RequisitionResponse submitRequisition(@PathVariable String id,
                                                 @AuthenticationPrincipal StockFlowPrincipal principal) {
        return requisitionService.submit(id, principal.userId());
    }

    @PostMapping("/requisitions/{id}/cancel")
    @PreAuthorize("hasAuthority('PROCUREMENT_REQUISITION_CREATE')")
    public RequisitionResponse cancelRequisition(@PathVariable String id,
                                                 @AuthenticationPrincipal StockFlowPrincipal principal) {
        return requisitionService.cancel(id, principal.userId());
    }

    @GetMapping("/requisitions/{id}")
    @PreAuthorize("hasAuthority('PROCUREMENT_REQUISITION_VIEW')")
    public RequisitionResponse getRequisition(@PathVariable String id) {
        return requisitionService.getById(id);
    }

    @GetMapping("/requisitions")
    @PreAuthorize("hasAuthority('PROCUREMENT_REQUISITION_VIEW')")
    public PagedResponse<RequisitionResponse> listRequisitions(
            @RequestParam(required = false) RequisitionStatus status,
            @RequestParam(required = false) String requesterId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return requisitionService.list(status, requesterId, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    // ── Purchase Orders ───────────────────────────────────────────────────────
    @PostMapping("/purchase-orders")
    @PreAuthorize("hasAuthority('PROCUREMENT_PO_CREATE')")
    public ResponseEntity<PurchaseOrderResponse> createPurchaseOrder(
            @Valid @RequestBody CreatePurchaseOrderRequest req,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
            @AuthenticationPrincipal StockFlowPrincipal principal) {
        // Validate external references BEFORE entering locked DB transaction
        ExternalProcurementClient.SupplierRef supplier = externalClient.validateSupplier(req.supplierId(), authHeader);
        ExternalProcurementClient.WarehouseRef warehouse = externalClient.validateWarehouse(req.deliveryWarehouseId(), authHeader);
        Map<String, ExternalProcurementClient.ProductRef> productRefs = validateProducts(req.items(), authHeader);

        PurchaseOrderResponse created = poService.create(
                req, supplier.displayName(), warehouse.name(), productRefs, idempotencyKey, principal.userId()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/purchase-orders/{id}")
    @PreAuthorize("hasAuthority('PROCUREMENT_PO_UPDATE')")
    public PurchaseOrderResponse updatePurchaseOrder(
            @PathVariable String id,
            @Valid @RequestBody UpdatePurchaseOrderRequest req,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
            @AuthenticationPrincipal StockFlowPrincipal principal) {
        Map<String, ExternalProcurementClient.ProductRef> productRefs =
                req.items() == null ? Map.of() : validateProducts(req.items(), authHeader);
        return poService.updateDraft(id, req, productRefs, principal.userId());
    }

    @PostMapping("/purchase-orders/{id}/submit")
    @PreAuthorize("hasAuthority('PROCUREMENT_PO_CREATE') or hasAuthority('PROCUREMENT_PO_UPDATE')")
    public PurchaseOrderResponse submitPurchaseOrder(@PathVariable String id,
                                                     @AuthenticationPrincipal StockFlowPrincipal principal) {
        return poService.submit(id, principal.userId());
    }

    @PostMapping("/purchase-orders/{id}/approve")
    @PreAuthorize("hasAuthority('PROCUREMENT_PO_APPROVE')")
    public PurchaseOrderResponse approvePurchaseOrder(@PathVariable String id,
                                                      @Valid @RequestBody(required = false) ApprovalActionRequest req,
                                                      @AuthenticationPrincipal StockFlowPrincipal principal) {
        return poService.approve(id, req, principal.userId());
    }

    @PostMapping("/purchase-orders/{id}/reject")
    @PreAuthorize("hasAuthority('PROCUREMENT_PO_REJECT')")
    public PurchaseOrderResponse rejectPurchaseOrder(@PathVariable String id,
                                                     @Valid @RequestBody(required = false) ApprovalActionRequest req,
                                                     @AuthenticationPrincipal StockFlowPrincipal principal) {
        return poService.reject(id, req, principal.userId());
    }

    @PostMapping("/purchase-orders/{id}/request-changes")
    @PreAuthorize("hasAuthority('PROCUREMENT_PO_APPROVE') or hasAuthority('PROCUREMENT_PO_REJECT')")
    public PurchaseOrderResponse requestChanges(@PathVariable String id,
                                                @Valid @RequestBody(required = false) ApprovalActionRequest req,
                                                @AuthenticationPrincipal StockFlowPrincipal principal) {
        return poService.requestChanges(id, req, principal.userId());
    }

    @PostMapping("/purchase-orders/{id}/cancel")
    @PreAuthorize("hasAuthority('PROCUREMENT_PO_CANCEL')")
    public PurchaseOrderResponse cancelPurchaseOrder(@PathVariable String id,
                                                     @Valid @RequestBody(required = false) CancelOrderRequest req,
                                                     @AuthenticationPrincipal StockFlowPrincipal principal) {
        return poService.cancel(id, req != null ? req.reason() : null, principal.userId());
    }

    @PostMapping("/purchase-orders/{id}/close")
    @PreAuthorize("hasAuthority('PROCUREMENT_PO_APPROVE') or hasAuthority('PROCUREMENT_PO_UPDATE')")
    public PurchaseOrderResponse closePurchaseOrder(@PathVariable String id,
                                                    @AuthenticationPrincipal StockFlowPrincipal principal) {
        return poService.close(id, principal.userId());
    }

    @GetMapping("/purchase-orders/{id}")
    @PreAuthorize("hasAuthority('PROCUREMENT_PO_VIEW')")
    public PurchaseOrderResponse getPurchaseOrder(@PathVariable String id) {
        return poService.getById(id);
    }

    @GetMapping("/purchase-orders")
    @PreAuthorize("hasAuthority('PROCUREMENT_PO_VIEW')")
    public PagedResponse<PurchaseOrderResponse> listPurchaseOrders(
            @RequestParam(required = false) PurchaseOrderStatus status,
            @RequestParam(required = false) String supplierId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return poService.list(status, supplierId, search, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    // ── Goods Receiving Notes ─────────────────────────────────────────────────
    @PostMapping("/grns")
    @PreAuthorize("hasAuthority('PROCUREMENT_GRN_CREATE')")
    public ResponseEntity<GrnResponse> createGrn(@Valid @RequestBody CreateGrnRequest req,
                                                 @AuthenticationPrincipal StockFlowPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(grnService.create(req, principal.userId()));
    }

    @PostMapping("/grns/{id}/accept")
    @PreAuthorize("hasAuthority('PROCUREMENT_GRN_ACCEPT')")
    public GrnResponse acceptGrn(@PathVariable String id,
                                 @Valid @RequestBody(required = false) GrnDecisionRequest req,
                                 @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
                                 @AuthenticationPrincipal StockFlowPrincipal principal) {
        GrnResponse accepted = grnService.accept(id, req != null ? req.notes() : null, principal.userId());
        if (externalClient.isInventoryDispatchEnabled()) {
            for (var receipt : accepted.receipts()) {
                grnService.dispatchSingleReceipt(receipt.id(), authHeader);
            }
            return grnService.getById(id);
        }
        return accepted;
    }

    @PostMapping("/grns/{id}/reject")
    @PreAuthorize("hasAuthority('PROCUREMENT_GRN_REJECT')")
    public GrnResponse rejectGrn(@PathVariable String id,
                                 @Valid @RequestBody(required = false) GrnDecisionRequest req,
                                 @AuthenticationPrincipal StockFlowPrincipal principal) {
        return grnService.reject(id, req != null ? req.notes() : null, principal.userId());
    }

    @GetMapping("/grns/{id}")
    @PreAuthorize("hasAuthority('PROCUREMENT_GRN_VIEW')")
    public GrnResponse getGrn(@PathVariable String id) {
        return grnService.getById(id);
    }

    @GetMapping("/grns")
    @PreAuthorize("hasAuthority('PROCUREMENT_GRN_VIEW')")
    public PagedResponse<GrnResponse> listGrns(
            @RequestParam(required = false) GrnStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return grnService.list(status, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    private Map<String, ExternalProcurementClient.ProductRef> validateProducts(
            java.util.List<PurchaseOrderItemRequest> items, String authHeader) {
        Map<String, ExternalProcurementClient.ProductRef> refs = new HashMap<>();
        for (PurchaseOrderItemRequest i : items) {
            if (!refs.containsKey(i.productId())) {
                refs.put(i.productId(), externalClient.validateProduct(i.productId(), authHeader));
            }
        }
        return refs;
    }
}
