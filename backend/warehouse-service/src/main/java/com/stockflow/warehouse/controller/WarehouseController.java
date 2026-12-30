package com.stockflow.warehouse.controller;

import com.stockflow.warehouse.dto.LocationDtos.AisleNode;
import com.stockflow.warehouse.dto.LocationDtos.AisleRequest;
import com.stockflow.warehouse.dto.LocationDtos.BinNode;
import com.stockflow.warehouse.dto.LocationDtos.BinRequest;
import com.stockflow.warehouse.dto.LocationDtos.LocationStatusRequest;
import com.stockflow.warehouse.dto.LocationDtos.RackNode;
import com.stockflow.warehouse.dto.LocationDtos.RackRequest;
import com.stockflow.warehouse.dto.LocationDtos.ShelfNode;
import com.stockflow.warehouse.dto.LocationDtos.ShelfRequest;
import com.stockflow.warehouse.dto.LocationDtos.WarehouseHierarchyResponse;
import com.stockflow.warehouse.dto.LocationDtos.WarehouseStatusRequest;
import com.stockflow.warehouse.dto.LocationDtos.ZoneNode;
import com.stockflow.warehouse.dto.LocationDtos.ZoneRequest;
import com.stockflow.warehouse.dto.PagedResponse;
import com.stockflow.warehouse.dto.WarehouseRequest;
import com.stockflow.warehouse.dto.WarehouseResponse;
import com.stockflow.warehouse.entity.WarehouseStatus;
import com.stockflow.warehouse.security.StockFlowPrincipal;
import com.stockflow.warehouse.service.WarehouseService;
import jakarta.validation.Valid;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/warehouses")
public class WarehouseController {

    private final WarehouseService warehouseService;

    public WarehouseController(WarehouseService warehouseService) {
        this.warehouseService = warehouseService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('WAREHOUSES_CREATE')")
    public ResponseEntity<WarehouseResponse> create(
            @Valid @RequestBody WarehouseRequest request,
            @AuthenticationPrincipal StockFlowPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(warehouseService.createWarehouse(request, principal.userId()));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('WAREHOUSES_VIEW')")
    public ResponseEntity<PagedResponse<WarehouseResponse>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) WarehouseStatus status,
            @RequestParam(required = false) String country,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir
    ) {
        return ResponseEntity.ok(warehouseService.listWarehouses(search, status, country, page, size, sortBy, sortDir));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('WAREHOUSES_VIEW')")
    public ResponseEntity<WarehouseResponse> getById(@PathVariable String id) {
        return ResponseEntity.ok(warehouseService.getWarehouse(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('WAREHOUSES_UPDATE')")
    public ResponseEntity<WarehouseResponse> update(
            @PathVariable String id,
            @Valid @RequestBody WarehouseRequest request,
            @AuthenticationPrincipal StockFlowPrincipal principal
    ) {
        return ResponseEntity.ok(warehouseService.updateWarehouse(id, request, principal.userId()));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('WAREHOUSES_MANAGE_STATUS')")
    public ResponseEntity<WarehouseResponse> changeStatus(
            @PathVariable String id,
            @Valid @RequestBody WarehouseStatusRequest request,
            @AuthenticationPrincipal StockFlowPrincipal principal
    ) {
        return ResponseEntity.ok(warehouseService.changeWarehouseStatus(id, request.status(), principal.userId()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('WAREHOUSES_DELETE')")
    public ResponseEntity<WarehouseResponse> deactivate(
            @PathVariable String id,
            @AuthenticationPrincipal StockFlowPrincipal principal
    ) {
        return ResponseEntity.ok(warehouseService.deactivateWarehouse(id, principal.userId()));
    }

    @GetMapping("/{id}/hierarchy")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('LOCATIONS_VIEW')")
    public ResponseEntity<WarehouseHierarchyResponse> hierarchy(@PathVariable String id) {
        return ResponseEntity.ok(warehouseService.getHierarchy(id));
    }

    // ---- Zones ----
    @PostMapping("/{warehouseId}/zones")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('LOCATIONS_CREATE')")
    public ResponseEntity<ZoneNode> createZone(
            @PathVariable String warehouseId,
            @Valid @RequestBody ZoneRequest request,
            @AuthenticationPrincipal StockFlowPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(warehouseService.createZone(warehouseId, request, principal.userId()));
    }

    @PatchMapping("/{warehouseId}/zones/{zoneId}/status")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('LOCATIONS_UPDATE')")
    public ResponseEntity<ZoneNode> setZoneStatus(
            @PathVariable String warehouseId,
            @PathVariable String zoneId,
            @Valid @RequestBody LocationStatusRequest request,
            @AuthenticationPrincipal StockFlowPrincipal principal
    ) {
        return ResponseEntity.ok(warehouseService.setZoneStatus(warehouseId, zoneId, request.status(), principal.userId()));
    }

    // ---- Aisles ----
    @PostMapping("/{warehouseId}/zones/{zoneId}/aisles")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('LOCATIONS_CREATE')")
    public ResponseEntity<AisleNode> createAisle(
            @PathVariable String warehouseId,
            @PathVariable String zoneId,
            @Valid @RequestBody AisleRequest request,
            @AuthenticationPrincipal StockFlowPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(warehouseService.createAisle(warehouseId, zoneId, request, principal.userId()));
    }

    @PatchMapping("/{warehouseId}/aisles/{aisleId}/status")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('LOCATIONS_UPDATE')")
    public ResponseEntity<AisleNode> setAisleStatus(
            @PathVariable String warehouseId,
            @PathVariable String aisleId,
            @Valid @RequestBody LocationStatusRequest request,
            @AuthenticationPrincipal StockFlowPrincipal principal
    ) {
        return ResponseEntity.ok(warehouseService.setAisleStatus(warehouseId, aisleId, request.status(), principal.userId()));
    }

    // ---- Racks ----
    @PostMapping("/{warehouseId}/aisles/{aisleId}/racks")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('LOCATIONS_CREATE')")
    public ResponseEntity<RackNode> createRack(
            @PathVariable String warehouseId,
            @PathVariable String aisleId,
            @Valid @RequestBody RackRequest request,
            @AuthenticationPrincipal StockFlowPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(warehouseService.createRack(warehouseId, aisleId, request, principal.userId()));
    }

    @PatchMapping("/{warehouseId}/racks/{rackId}/status")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('LOCATIONS_UPDATE')")
    public ResponseEntity<RackNode> setRackStatus(
            @PathVariable String warehouseId,
            @PathVariable String rackId,
            @Valid @RequestBody LocationStatusRequest request,
            @AuthenticationPrincipal StockFlowPrincipal principal
    ) {
        return ResponseEntity.ok(warehouseService.setRackStatus(warehouseId, rackId, request.status(), principal.userId()));
    }

    // ---- Shelves ----
    @PostMapping("/{warehouseId}/racks/{rackId}/shelves")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('LOCATIONS_CREATE')")
    public ResponseEntity<ShelfNode> createShelf(
            @PathVariable String warehouseId,
            @PathVariable String rackId,
            @Valid @RequestBody ShelfRequest request,
            @AuthenticationPrincipal StockFlowPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(warehouseService.createShelf(warehouseId, rackId, request, principal.userId()));
    }

    @PatchMapping("/{warehouseId}/shelves/{shelfId}/status")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('LOCATIONS_UPDATE')")
    public ResponseEntity<ShelfNode> setShelfStatus(
            @PathVariable String warehouseId,
            @PathVariable String shelfId,
            @Valid @RequestBody LocationStatusRequest request,
            @AuthenticationPrincipal StockFlowPrincipal principal
    ) {
        return ResponseEntity.ok(warehouseService.setShelfStatus(warehouseId, shelfId, request.status(), principal.userId()));
    }

    // ---- Bins ----
    @PostMapping("/{warehouseId}/shelves/{shelfId}/bins")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('LOCATIONS_CREATE')")
    public ResponseEntity<BinNode> createBin(
            @PathVariable String warehouseId,
            @PathVariable String shelfId,
            @Valid @RequestBody BinRequest request,
            @AuthenticationPrincipal StockFlowPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(warehouseService.createBin(warehouseId, shelfId, request, principal.userId()));
    }

    @PatchMapping("/{warehouseId}/bins/{binId}/status")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('LOCATIONS_UPDATE')")
    public ResponseEntity<BinNode> setBinStatus(
            @PathVariable String warehouseId,
            @PathVariable String binId,
            @Valid @RequestBody LocationStatusRequest request,
            @AuthenticationPrincipal StockFlowPrincipal principal
    ) {
        return ResponseEntity.ok(warehouseService.setBinStatus(warehouseId, binId, request.status(), principal.userId()));
    }

    // ---- Lookups (InventoryService integration contract) ----
    @GetMapping("/locations/by-path/{locationPath}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('LOCATIONS_VIEW')")
    public ResponseEntity<BinNode> getByLocationPath(@PathVariable String locationPath) {
        return ResponseEntity.ok(warehouseService.getBinByLocationPath(locationPath));
    }

    @GetMapping("/locations/by-barcode/{barcode}")
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('LOCATIONS_VIEW')")
    public ResponseEntity<BinNode> getByBarcode(@PathVariable String barcode) {
        return ResponseEntity.ok(warehouseService.getBinByBarcode(barcode));
    }
}
