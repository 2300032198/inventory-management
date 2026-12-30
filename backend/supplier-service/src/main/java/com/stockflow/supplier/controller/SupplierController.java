package com.stockflow.supplier.controller;

import com.stockflow.supplier.dto.PagedResponse;
import com.stockflow.supplier.dto.SupplierAddressRequest;
import com.stockflow.supplier.dto.SupplierAddressResponse;
import com.stockflow.supplier.dto.SupplierContactRequest;
import com.stockflow.supplier.dto.SupplierContactResponse;
import com.stockflow.supplier.dto.SupplierProductRequest;
import com.stockflow.supplier.dto.SupplierProductResponse;
import com.stockflow.supplier.dto.SupplierRequest;
import com.stockflow.supplier.dto.SupplierResponse;
import com.stockflow.supplier.dto.SupplierStatusRequest;
import com.stockflow.supplier.entity.SupplierStatus;
import com.stockflow.supplier.security.StockFlowPrincipal;
import com.stockflow.supplier.service.SupplierService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/suppliers")
public class SupplierController {

    private final SupplierService supplierService;

    public SupplierController(SupplierService supplierService) {
        this.supplierService = supplierService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('SUPPLIERS_CREATE')")
    public ResponseEntity<SupplierResponse> create(
            @Valid @RequestBody SupplierRequest request,
            @AuthenticationPrincipal StockFlowPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(supplierService.create(request, principal.userId()));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('SUPPLIERS_VIEW')")
    public ResponseEntity<PagedResponse<SupplierResponse>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) SupplierStatus status,
            @RequestParam(required = false) String country,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir
    ) {
        return ResponseEntity.ok(supplierService.list(search, status, country, page, size, sortBy, sortDir));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('SUPPLIERS_VIEW')")
    public ResponseEntity<SupplierResponse> getById(@PathVariable String id) {
        return ResponseEntity.ok(supplierService.getById(id));
    }

    @GetMapping("/code/{code}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('SUPPLIERS_VIEW')")
    public ResponseEntity<SupplierResponse> getByCode(@PathVariable String code) {
        return ResponseEntity.ok(supplierService.getByCode(code));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('SUPPLIERS_UPDATE')")
    public ResponseEntity<SupplierResponse> update(
            @PathVariable String id,
            @Valid @RequestBody SupplierRequest request,
            @AuthenticationPrincipal StockFlowPrincipal principal
    ) {
        return ResponseEntity.ok(supplierService.update(id, request, principal.userId()));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('SUPPLIERS_MANAGE_STATUS')")
    public ResponseEntity<SupplierResponse> changeStatus(
            @PathVariable String id,
            @Valid @RequestBody SupplierStatusRequest request,
            @AuthenticationPrincipal StockFlowPrincipal principal
    ) {
        return ResponseEntity.ok(supplierService.changeStatus(id, request.status(), principal.userId()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('SUPPLIERS_DELETE')")
    public ResponseEntity<SupplierResponse> deactivate(
            @PathVariable String id,
            @AuthenticationPrincipal StockFlowPrincipal principal
    ) {
        return ResponseEntity.ok(supplierService.deactivate(id, principal.userId()));
    }

    // ---- Addresses ----

    @PostMapping("/{id}/addresses")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('SUPPLIERS_MANAGE_CONTACTS')")
    public ResponseEntity<SupplierAddressResponse> addAddress(
            @PathVariable String id,
            @Valid @RequestBody SupplierAddressRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(supplierService.addAddress(id, request));
    }

    @PutMapping("/{id}/addresses/{addressId}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('SUPPLIERS_MANAGE_CONTACTS')")
    public ResponseEntity<SupplierAddressResponse> updateAddress(
            @PathVariable String id,
            @PathVariable String addressId,
            @Valid @RequestBody SupplierAddressRequest request
    ) {
        return ResponseEntity.ok(supplierService.updateAddress(id, addressId, request));
    }

    @DeleteMapping("/{id}/addresses/{addressId}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('SUPPLIERS_MANAGE_CONTACTS')")
    public ResponseEntity<Void> deleteAddress(@PathVariable String id, @PathVariable String addressId) {
        supplierService.deleteAddress(id, addressId);
        return ResponseEntity.noContent().build();
    }

    // ---- Contacts ----

    @PostMapping("/{id}/contacts")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('SUPPLIERS_MANAGE_CONTACTS')")
    public ResponseEntity<SupplierContactResponse> addContact(
            @PathVariable String id,
            @Valid @RequestBody SupplierContactRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(supplierService.addContact(id, request));
    }

    @PutMapping("/{id}/contacts/{contactId}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('SUPPLIERS_MANAGE_CONTACTS')")
    public ResponseEntity<SupplierContactResponse> updateContact(
            @PathVariable String id,
            @PathVariable String contactId,
            @Valid @RequestBody SupplierContactRequest request
    ) {
        return ResponseEntity.ok(supplierService.updateContact(id, contactId, request));
    }

    @DeleteMapping("/{id}/contacts/{contactId}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('SUPPLIERS_MANAGE_CONTACTS')")
    public ResponseEntity<SupplierContactResponse> deactivateContact(
            @PathVariable String id,
            @PathVariable String contactId
    ) {
        return ResponseEntity.ok(supplierService.deactivateContact(id, contactId));
    }

    // ---- Supplier-Product Mappings ----

    @PostMapping("/{id}/products")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('SUPPLIERS_MANAGE_PRODUCTS')")
    public ResponseEntity<SupplierProductResponse> linkProduct(
            @PathVariable String id,
            @Valid @RequestBody SupplierProductRequest request,
            @AuthenticationPrincipal StockFlowPrincipal principal,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(supplierService.linkProduct(id, request, principal.userId(), authHeader));
    }

    @PutMapping("/{id}/products/{mappingId}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('SUPPLIERS_MANAGE_PRODUCTS')")
    public ResponseEntity<SupplierProductResponse> updateLinkedProduct(
            @PathVariable String id,
            @PathVariable String mappingId,
            @Valid @RequestBody SupplierProductRequest request,
            @AuthenticationPrincipal StockFlowPrincipal principal
    ) {
        return ResponseEntity.ok(supplierService.updateLinkedProduct(id, mappingId, request, principal.userId()));
    }
}
