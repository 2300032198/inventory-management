package com.stockflow.warehouse.service;

import com.stockflow.warehouse.dto.LocationDtos.AisleNode;
import com.stockflow.warehouse.dto.LocationDtos.AisleRequest;
import com.stockflow.warehouse.dto.LocationDtos.BinNode;
import com.stockflow.warehouse.dto.LocationDtos.BinRequest;
import com.stockflow.warehouse.dto.LocationDtos.RackNode;
import com.stockflow.warehouse.dto.LocationDtos.RackRequest;
import com.stockflow.warehouse.dto.LocationDtos.ShelfNode;
import com.stockflow.warehouse.dto.LocationDtos.ShelfRequest;
import com.stockflow.warehouse.dto.LocationDtos.WarehouseHierarchyResponse;
import com.stockflow.warehouse.dto.LocationDtos.ZoneNode;
import com.stockflow.warehouse.dto.LocationDtos.ZoneRequest;
import com.stockflow.warehouse.dto.PagedResponse;
import com.stockflow.warehouse.dto.WarehouseRequest;
import com.stockflow.warehouse.dto.WarehouseResponse;
import com.stockflow.warehouse.entity.Aisle;
import com.stockflow.warehouse.entity.Bin;
import com.stockflow.warehouse.entity.LocationStatus;
import com.stockflow.warehouse.entity.Rack;
import com.stockflow.warehouse.entity.Shelf;
import com.stockflow.warehouse.entity.Warehouse;
import com.stockflow.warehouse.entity.WarehouseStatus;
import com.stockflow.warehouse.entity.Zone;
import com.stockflow.warehouse.event.WarehouseEventEnvelope;
import com.stockflow.warehouse.event.WarehouseEventOutboxService;
import com.stockflow.warehouse.exception.WarehouseException;
import com.stockflow.warehouse.repository.AisleRepository;
import com.stockflow.warehouse.repository.BinRepository;
import com.stockflow.warehouse.repository.RackRepository;
import com.stockflow.warehouse.repository.ShelfRepository;
import com.stockflow.warehouse.repository.WarehouseRepository;
import com.stockflow.warehouse.repository.WarehouseSpecifications;
import com.stockflow.warehouse.repository.ZoneRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class WarehouseService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "name", "warehouseCode", "city", "countryCode", "status", "warehouseType", "createdAt", "updatedAt"
    );

    private final WarehouseRepository warehouseRepository;
    private final ZoneRepository zoneRepository;
    private final AisleRepository aisleRepository;
    private final RackRepository rackRepository;
    private final ShelfRepository shelfRepository;
    private final BinRepository binRepository;
    private final WarehouseEventOutboxService outboxService;

    public WarehouseService(
            WarehouseRepository warehouseRepository,
            ZoneRepository zoneRepository,
            AisleRepository aisleRepository,
            RackRepository rackRepository,
            ShelfRepository shelfRepository,
            BinRepository binRepository,
            WarehouseEventOutboxService outboxService
    ) {
        this.warehouseRepository = warehouseRepository;
        this.zoneRepository = zoneRepository;
        this.aisleRepository = aisleRepository;
        this.rackRepository = rackRepository;
        this.shelfRepository = shelfRepository;
        this.binRepository = binRepository;
        this.outboxService = outboxService;
    }

    // ---- Warehouses ----

    @Transactional
    public WarehouseResponse createWarehouse(WarehouseRequest req, String actorId) {
        String code = req.warehouseCode().trim().toUpperCase();
        if (warehouseRepository.existsByWarehouseCodeIgnoreCase(code)) {
            throw new WarehouseException(HttpStatus.CONFLICT, "WAREHOUSE_CODE_EXISTS",
                    "A warehouse with code '" + code + "' already exists.");
        }
        Warehouse saved = warehouseRepository.save(new Warehouse(
                code, req.name(), req.description(), req.warehouseType(),
                req.status() == null ? WarehouseStatus.ACTIVE : req.status(),
                req.addressLine1(), req.addressLine2(), req.city(), req.state(), req.postalCode(),
                req.countryCode(), req.timezone(), req.contactName(), req.contactEmail(), req.contactPhone(),
                req.totalCapacity(), req.capacityUnit(), actorId
        ));
        outboxService.enqueue(WarehouseEventEnvelope.AGGREGATE_WAREHOUSE, saved.getId(),
                WarehouseEventEnvelope.WAREHOUSE_CREATED, actorId,
                Map.of("id", saved.getId(), "warehouseCode", saved.getWarehouseCode(), "name", saved.getName(), "status", saved.getStatus().name()));
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public WarehouseResponse getWarehouse(String id) {
        return toResponse(findWarehouseOrThrow(id));
    }

    @Transactional(readOnly = true)
    public PagedResponse<WarehouseResponse> listWarehouses(
            String search, WarehouseStatus status, String countryCode,
            int page, int size, String sortBy, String sortDir
    ) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 100);
        String safeSort = (sortBy != null && ALLOWED_SORT_FIELDS.contains(sortBy)) ? sortBy : "createdAt";
        Sort.Direction dir = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(dir, safeSort));

        Page<Warehouse> result = warehouseRepository.findAll(
                WarehouseSpecifications.withFilters(search, status, countryCode), pageable);
        return new PagedResponse<>(
                result.getContent().stream().map(this::toResponse).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(),
                result.getTotalPages(), result.isFirst(), result.isLast()
        );
    }

    @Transactional
    public WarehouseResponse updateWarehouse(String id, WarehouseRequest req, String actorId) {
        Warehouse w = findWarehouseOrThrow(id);
        String code = req.warehouseCode().trim().toUpperCase();
        if (warehouseRepository.existsByWarehouseCodeIgnoreCaseAndIdNot(code, id)) {
            throw new WarehouseException(HttpStatus.CONFLICT, "WAREHOUSE_CODE_EXISTS",
                    "A warehouse with code '" + code + "' already exists.");
        }
        w.update(code, req.name(), req.description(), req.warehouseType(),
                req.addressLine1(), req.addressLine2(), req.city(), req.state(), req.postalCode(),
                req.countryCode(), req.timezone(), req.contactName(), req.contactEmail(), req.contactPhone(),
                req.totalCapacity(), req.capacityUnit(), actorId);
        Warehouse saved = warehouseRepository.save(w);
        outboxService.enqueue(WarehouseEventEnvelope.AGGREGATE_WAREHOUSE, saved.getId(),
                WarehouseEventEnvelope.WAREHOUSE_UPDATED, actorId,
                Map.of("id", saved.getId(), "warehouseCode", saved.getWarehouseCode(), "name", saved.getName()));
        return toResponse(saved);
    }

    @Transactional
    public WarehouseResponse changeWarehouseStatus(String id, WarehouseStatus status, String actorId) {
        Warehouse w = findWarehouseOrThrow(id);
        if ((status == WarehouseStatus.INACTIVE || status == WarehouseStatus.CLOSED)
                && zoneRepository.existsByWarehouseIdAndStatus(id, LocationStatus.ACTIVE)) {
            throw new WarehouseException(HttpStatus.CONFLICT, "WAREHOUSE_HAS_ACTIVE_ZONES",
                    "Cannot deactivate or close a warehouse while it has active zones.");
        }
        w.changeStatus(status, actorId);
        Warehouse saved = warehouseRepository.save(w);
        outboxService.enqueue(WarehouseEventEnvelope.AGGREGATE_WAREHOUSE, saved.getId(),
                WarehouseEventEnvelope.WAREHOUSE_STATUS_CHANGED, actorId,
                Map.of("id", saved.getId(), "warehouseCode", saved.getWarehouseCode(), "status", status.name()));
        return toResponse(saved);
    }

    @Transactional
    public WarehouseResponse deactivateWarehouse(String id, String actorId) {
        return changeWarehouseStatus(id, WarehouseStatus.INACTIVE, actorId);
    }

    // ---- Bulk Hierarchy Retrieval (no N+1) ----

    @Transactional(readOnly = true)
    public WarehouseHierarchyResponse getHierarchy(String warehouseId) {
        Warehouse warehouse = findWarehouseOrThrow(warehouseId);
        List<Zone> zones = zoneRepository.findByWarehouseIdOrderByZoneCodeAsc(warehouseId);
        if (zones.isEmpty()) {
            return new WarehouseHierarchyResponse(toResponse(warehouse), List.of());
        }

        List<String> zoneIds = zones.stream().map(Zone::getId).toList();
        List<Aisle> aisles = aisleRepository.findByZoneIdInOrderByAisleCodeAsc(zoneIds);
        List<String> aisleIds = aisles.stream().map(Aisle::getId).toList();

        List<Rack> racks = aisleIds.isEmpty() ? List.of() : rackRepository.findByAisleIdInOrderByRackCodeAsc(aisleIds);
        List<String> rackIds = racks.stream().map(Rack::getId).toList();

        List<Shelf> shelves = rackIds.isEmpty() ? List.of() : shelfRepository.findByRackIdInOrderByLevelNumberAscShelfCodeAsc(rackIds);
        List<Bin> bins = binRepository.findByWarehouseIdOrderByLocationPathAsc(warehouseId);

        Map<String, List<BinNode>> binsByShelf = bins.stream()
                .map(this::toBinNode)
                .collect(Collectors.groupingBy(BinNode::shelfId));

        Map<String, List<ShelfNode>> shelvesByRack = shelves.stream()
                .map(s -> new ShelfNode(s.getId(), s.getRack().getId(), s.getShelfCode(), s.getName(),
                        s.getLevelNumber(), s.getMaximumCapacity(), s.getCapacityUnit(), s.getStatus(),
                        binsByShelf.getOrDefault(s.getId(), List.of())))
                .collect(Collectors.groupingBy(ShelfNode::rackId));

        Map<String, List<RackNode>> racksByAisle = racks.stream()
                .map(r -> new RackNode(r.getId(), r.getAisle().getId(), r.getRackCode(), r.getName(),
                        r.getRackType(), r.getMaximumCapacity(), r.getCapacityUnit(), r.getStatus(),
                        shelvesByRack.getOrDefault(r.getId(), List.of())))
                .collect(Collectors.groupingBy(RackNode::aisleId));

        Map<String, List<AisleNode>> aislesByZone = aisles.stream()
                .map(a -> new AisleNode(a.getId(), a.getZone().getId(), a.getAisleCode(), a.getName(),
                        a.getStatus(), racksByAisle.getOrDefault(a.getId(), List.of())))
                .collect(Collectors.groupingBy(AisleNode::zoneId));

        List<ZoneNode> zoneNodes = zones.stream()
                .map(z -> new ZoneNode(z.getId(), warehouseId, z.getZoneCode(), z.getName(),
                        z.getDescription(), z.getZoneType(), z.getStatus(),
                        aislesByZone.getOrDefault(z.getId(), List.of())))
                .toList();

        return new WarehouseHierarchyResponse(toResponse(warehouse), zoneNodes);
    }

    // ---- Zones ----

    @Transactional
    public ZoneNode createZone(String warehouseId, ZoneRequest req, String actorId) {
        Warehouse w = findWarehouseOrThrow(warehouseId);
        String code = req.zoneCode().trim().toUpperCase();
        if (zoneRepository.existsByWarehouseIdAndZoneCodeIgnoreCase(warehouseId, code)) {
            throw new WarehouseException(HttpStatus.CONFLICT, "ZONE_CODE_EXISTS",
                    "Zone code '" + code + "' already exists in this warehouse.");
        }
        Zone saved = zoneRepository.save(new Zone(w, code, req.name(), req.description(), req.zoneType()));
        outboxService.enqueue(WarehouseEventEnvelope.AGGREGATE_LOCATION, saved.getId(),
                WarehouseEventEnvelope.ZONE_CREATED, actorId,
                Map.of("id", saved.getId(), "warehouseId", warehouseId, "zoneCode", saved.getZoneCode()));
        return new ZoneNode(saved.getId(), warehouseId, saved.getZoneCode(), saved.getName(),
                saved.getDescription(), saved.getZoneType(), saved.getStatus(), List.of());
    }

    @Transactional
    public ZoneNode setZoneStatus(String warehouseId, String zoneId, LocationStatus status, String actorId) {
        Zone z = zoneRepository.findById(zoneId)
                .filter(item -> item.getWarehouse().getId().equals(warehouseId))
                .orElseThrow(() -> new WarehouseException(HttpStatus.NOT_FOUND, "ZONE_NOT_FOUND", "Zone not found."));
        if (status == LocationStatus.INACTIVE && aisleRepository.existsByZoneIdAndStatus(zoneId, LocationStatus.ACTIVE)) {
            throw new WarehouseException(HttpStatus.CONFLICT, "ZONE_HAS_ACTIVE_AISLES",
                    "Cannot deactivate a zone that has active aisles.");
        }
        z.setStatus(status);
        Zone saved = zoneRepository.save(z);
        outboxService.enqueue(WarehouseEventEnvelope.AGGREGATE_LOCATION, saved.getId(),
                WarehouseEventEnvelope.LOCATION_STATUS_CHANGED, actorId,
                Map.of("id", saved.getId(), "level", "ZONE", "status", status.name()));
        return new ZoneNode(saved.getId(), warehouseId, saved.getZoneCode(), saved.getName(),
                saved.getDescription(), saved.getZoneType(), saved.getStatus(), List.of());
    }

    // ---- Aisles ----

    @Transactional
    public AisleNode createAisle(String warehouseId, String zoneId, AisleRequest req, String actorId) {
        Zone z = zoneRepository.findById(zoneId)
                .filter(item -> item.getWarehouse().getId().equals(warehouseId))
                .orElseThrow(() -> new WarehouseException(HttpStatus.NOT_FOUND, "ZONE_NOT_FOUND", "Zone not found."));
        String code = req.aisleCode().trim().toUpperCase();
        if (aisleRepository.existsByZoneIdAndAisleCodeIgnoreCase(zoneId, code)) {
            throw new WarehouseException(HttpStatus.CONFLICT, "AISLE_CODE_EXISTS",
                    "Aisle code '" + code + "' already exists in this zone.");
        }
        Aisle saved = aisleRepository.save(new Aisle(z, code, req.name()));
        outboxService.enqueue(WarehouseEventEnvelope.AGGREGATE_LOCATION, saved.getId(),
                WarehouseEventEnvelope.AISLE_CREATED, actorId,
                Map.of("id", saved.getId(), "zoneId", zoneId, "aisleCode", saved.getAisleCode()));
        return new AisleNode(saved.getId(), zoneId, saved.getAisleCode(), saved.getName(), saved.getStatus(), List.of());
    }

    @Transactional
    public AisleNode setAisleStatus(String warehouseId, String aisleId, LocationStatus status, String actorId) {
        Aisle a = aisleRepository.findById(aisleId)
                .filter(item -> item.getZone().getWarehouse().getId().equals(warehouseId))
                .orElseThrow(() -> new WarehouseException(HttpStatus.NOT_FOUND, "AISLE_NOT_FOUND", "Aisle not found."));
        if (status == LocationStatus.INACTIVE && rackRepository.existsByAisleIdAndStatus(aisleId, LocationStatus.ACTIVE)) {
            throw new WarehouseException(HttpStatus.CONFLICT, "AISLE_HAS_ACTIVE_RACKS",
                    "Cannot deactivate an aisle that has active racks.");
        }
        a.setStatus(status);
        Aisle saved = aisleRepository.save(a);
        outboxService.enqueue(WarehouseEventEnvelope.AGGREGATE_LOCATION, saved.getId(),
                WarehouseEventEnvelope.LOCATION_STATUS_CHANGED, actorId,
                Map.of("id", saved.getId(), "level", "AISLE", "status", status.name()));
        return new AisleNode(saved.getId(), saved.getZone().getId(), saved.getAisleCode(), saved.getName(), saved.getStatus(), List.of());
    }

    // ---- Racks ----

    @Transactional
    public RackNode createRack(String warehouseId, String aisleId, RackRequest req, String actorId) {
        Aisle a = aisleRepository.findById(aisleId)
                .filter(item -> item.getZone().getWarehouse().getId().equals(warehouseId))
                .orElseThrow(() -> new WarehouseException(HttpStatus.NOT_FOUND, "AISLE_NOT_FOUND", "Aisle not found."));
        String code = req.rackCode().trim().toUpperCase();
        if (rackRepository.existsByAisleIdAndRackCodeIgnoreCase(aisleId, code)) {
            throw new WarehouseException(HttpStatus.CONFLICT, "RACK_CODE_EXISTS",
                    "Rack code '" + code + "' already exists in this aisle.");
        }
        Rack saved = rackRepository.save(new Rack(a, code, req.name(), req.rackType(), req.maximumCapacity(), req.capacityUnit()));
        outboxService.enqueue(WarehouseEventEnvelope.AGGREGATE_LOCATION, saved.getId(),
                WarehouseEventEnvelope.RACK_CREATED, actorId,
                Map.of("id", saved.getId(), "aisleId", aisleId, "rackCode", saved.getRackCode()));
        return new RackNode(saved.getId(), aisleId, saved.getRackCode(), saved.getName(), saved.getRackType(),
                saved.getMaximumCapacity(), saved.getCapacityUnit(), saved.getStatus(), List.of());
    }

    @Transactional
    public RackNode setRackStatus(String warehouseId, String rackId, LocationStatus status, String actorId) {
        Rack r = rackRepository.findById(rackId)
                .filter(item -> item.getAisle().getZone().getWarehouse().getId().equals(warehouseId))
                .orElseThrow(() -> new WarehouseException(HttpStatus.NOT_FOUND, "RACK_NOT_FOUND", "Rack not found."));
        if (status == LocationStatus.INACTIVE && shelfRepository.existsByRackIdAndStatus(rackId, LocationStatus.ACTIVE)) {
            throw new WarehouseException(HttpStatus.CONFLICT, "RACK_HAS_ACTIVE_SHELVES",
                    "Cannot deactivate a rack that has active shelves.");
        }
        r.setStatus(status);
        Rack saved = rackRepository.save(r);
        outboxService.enqueue(WarehouseEventEnvelope.AGGREGATE_LOCATION, saved.getId(),
                WarehouseEventEnvelope.LOCATION_STATUS_CHANGED, actorId,
                Map.of("id", saved.getId(), "level", "RACK", "status", status.name()));
        return new RackNode(saved.getId(), saved.getAisle().getId(), saved.getRackCode(), saved.getName(),
                saved.getRackType(), saved.getMaximumCapacity(), saved.getCapacityUnit(), saved.getStatus(), List.of());
    }

    // ---- Shelves ----

    @Transactional
    public ShelfNode createShelf(String warehouseId, String rackId, ShelfRequest req, String actorId) {
        Rack r = rackRepository.findById(rackId)
                .filter(item -> item.getAisle().getZone().getWarehouse().getId().equals(warehouseId))
                .orElseThrow(() -> new WarehouseException(HttpStatus.NOT_FOUND, "RACK_NOT_FOUND", "Rack not found."));
        String code = req.shelfCode().trim().toUpperCase();
        if (shelfRepository.existsByRackIdAndShelfCodeIgnoreCase(rackId, code)) {
            throw new WarehouseException(HttpStatus.CONFLICT, "SHELF_CODE_EXISTS",
                    "Shelf code '" + code + "' already exists in this rack.");
        }
        Shelf saved = shelfRepository.save(new Shelf(r, code, req.name(), req.levelNumber(), req.maximumCapacity(), req.capacityUnit()));
        outboxService.enqueue(WarehouseEventEnvelope.AGGREGATE_LOCATION, saved.getId(),
                WarehouseEventEnvelope.SHELF_CREATED, actorId,
                Map.of("id", saved.getId(), "rackId", rackId, "shelfCode", saved.getShelfCode()));
        return new ShelfNode(saved.getId(), rackId, saved.getShelfCode(), saved.getName(), saved.getLevelNumber(),
                saved.getMaximumCapacity(), saved.getCapacityUnit(), saved.getStatus(), List.of());
    }

    @Transactional
    public ShelfNode setShelfStatus(String warehouseId, String shelfId, LocationStatus status, String actorId) {
        Shelf s = shelfRepository.findById(shelfId)
                .filter(item -> item.getRack().getAisle().getZone().getWarehouse().getId().equals(warehouseId))
                .orElseThrow(() -> new WarehouseException(HttpStatus.NOT_FOUND, "SHELF_NOT_FOUND", "Shelf not found."));
        if (status == LocationStatus.INACTIVE && binRepository.existsByShelfIdAndStatus(shelfId, LocationStatus.ACTIVE)) {
            throw new WarehouseException(HttpStatus.CONFLICT, "SHELF_HAS_ACTIVE_BINS",
                    "Cannot deactivate a shelf that has active bins.");
        }
        s.setStatus(status);
        Shelf saved = shelfRepository.save(s);
        outboxService.enqueue(WarehouseEventEnvelope.AGGREGATE_LOCATION, saved.getId(),
                WarehouseEventEnvelope.LOCATION_STATUS_CHANGED, actorId,
                Map.of("id", saved.getId(), "level", "SHELF", "status", status.name()));
        return new ShelfNode(saved.getId(), saved.getRack().getId(), saved.getShelfCode(), saved.getName(),
                saved.getLevelNumber(), saved.getMaximumCapacity(), saved.getCapacityUnit(), saved.getStatus(), List.of());
    }

    // ---- Bins ----

    @Transactional
    public BinNode createBin(String warehouseId, String shelfId, BinRequest req, String actorId) {
        Shelf s = shelfRepository.findById(shelfId)
                .filter(item -> item.getRack().getAisle().getZone().getWarehouse().getId().equals(warehouseId))
                .orElseThrow(() -> new WarehouseException(HttpStatus.NOT_FOUND, "SHELF_NOT_FOUND", "Shelf not found."));

        String binCode = req.binCode().trim().toUpperCase();
        String barcode = (req.barcode() == null || req.barcode().isBlank()) ? null : req.barcode().trim();

        if (binRepository.existsByShelfIdAndBinCodeIgnoreCase(shelfId, binCode)) {
            throw new WarehouseException(HttpStatus.CONFLICT, "BIN_CODE_EXISTS",
                    "Bin code '" + binCode + "' already exists on this shelf.");
        }
        if (barcode != null && binRepository.existsByBarcode(barcode)) {
            throw new WarehouseException(HttpStatus.CONFLICT, "BIN_BARCODE_EXISTS",
                    "A bin with barcode '" + barcode + "' already exists.");
        }

        String path = buildLocationPath(
                s.getRack().getAisle().getZone().getWarehouse().getWarehouseCode(),
                s.getRack().getAisle().getZone().getZoneCode(),
                s.getRack().getAisle().getAisleCode(),
                s.getRack().getRackCode(),
                s.getShelfCode(),
                binCode
        );
        if (binRepository.existsByLocationPathIgnoreCase(path)) {
            throw new WarehouseException(HttpStatus.CONFLICT, "LOCATION_PATH_EXISTS",
                    "Location path '" + path + "' already exists.");
        }

        Bin saved = binRepository.save(new Bin(s, warehouseId, binCode, path, req.name(), barcode,
                req.binType(), req.maximumCapacity(), req.capacityUnit()));
        outboxService.enqueue(WarehouseEventEnvelope.AGGREGATE_LOCATION, saved.getId(),
                WarehouseEventEnvelope.BIN_CREATED, actorId,
                Map.of("id", saved.getId(), "warehouseId", warehouseId, "locationPath", saved.getLocationPath(), "binCode", saved.getBinCode()));
        return toBinNode(saved);
    }

    @Transactional
    public BinNode setBinStatus(String warehouseId, String binId, LocationStatus status, String actorId) {
        Bin b = binRepository.findById(binId)
                .filter(item -> item.getWarehouseId().equals(warehouseId))
                .orElseThrow(() -> new WarehouseException(HttpStatus.NOT_FOUND, "BIN_NOT_FOUND", "Bin not found."));
        b.setStatus(status);
        Bin saved = binRepository.save(b);
        outboxService.enqueue(WarehouseEventEnvelope.AGGREGATE_LOCATION, saved.getId(),
                WarehouseEventEnvelope.LOCATION_STATUS_CHANGED, actorId,
                Map.of("id", saved.getId(), "level", "BIN", "locationPath", saved.getLocationPath(), "status", status.name()));
        return toBinNode(saved);
    }

    @Transactional(readOnly = true)
    public BinNode getBinByLocationPath(String locationPath) {
        Bin b = binRepository.findByLocationPathIgnoreCase(locationPath.trim())
                .orElseThrow(() -> new WarehouseException(HttpStatus.NOT_FOUND, "LOCATION_NOT_FOUND",
                        "Location not found: " + locationPath));
        return toBinNode(b);
    }

    @Transactional(readOnly = true)
    public BinNode getBinByBarcode(String barcode) {
        Bin b = binRepository.findByBarcode(barcode.trim())
                .orElseThrow(() -> new WarehouseException(HttpStatus.NOT_FOUND, "BIN_NOT_FOUND",
                        "Bin not found for barcode: " + barcode));
        return toBinNode(b);
    }

    public static String buildLocationPath(String wh, String z, String a, String r, String s, String b) {
        return String.join("-", wh, z, a, r, s, b).toUpperCase();
    }

    private Warehouse findWarehouseOrThrow(String id) {
        return warehouseRepository.findById(id)
                .orElseThrow(() -> new WarehouseException(HttpStatus.NOT_FOUND, "WAREHOUSE_NOT_FOUND",
                        "Warehouse not found: " + id));
    }

    private WarehouseResponse toResponse(Warehouse w) {
        return new WarehouseResponse(
                w.getId(), w.getWarehouseCode(), w.getName(), w.getDescription(), w.getWarehouseType(),
                w.getStatus(), w.getAddressLine1(), w.getAddressLine2(), w.getCity(), w.getState(),
                w.getPostalCode(), w.getCountryCode(), w.getTimezone(), w.getContactName(),
                w.getContactEmail(), w.getContactPhone(), w.getTotalCapacity(), w.getCapacityUnit(),
                w.getVersion(), w.getCreatedAt(), w.getUpdatedAt(), w.getCreatedBy(), w.getUpdatedBy()
        );
    }

    private BinNode toBinNode(Bin b) {
        return new BinNode(
                b.getId(), b.getShelf().getId(), b.getWarehouseId(), b.getBinCode(), b.getLocationPath(),
                b.getName(), b.getBarcode(), b.getBinType(), b.getMaximumCapacity(), b.getCapacityUnit(), b.getStatus()
        );
    }
}
