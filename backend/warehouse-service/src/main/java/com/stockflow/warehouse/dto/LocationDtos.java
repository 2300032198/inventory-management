package com.stockflow.warehouse.dto;

import com.stockflow.warehouse.entity.BinType;
import com.stockflow.warehouse.entity.LocationStatus;
import com.stockflow.warehouse.entity.WarehouseStatus;
import com.stockflow.warehouse.entity.ZoneType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public final class LocationDtos {

    private LocationDtos() {}

    public record WarehouseStatusRequest(@NotNull WarehouseStatus status) {}
    public record LocationStatusRequest(@NotNull LocationStatus status) {}

    public record ZoneRequest(
            @NotBlank @Size(max = 32) @Pattern(regexp = "^[A-Za-z0-9._-]+$") String zoneCode,
            @NotBlank @Size(max = 150) String name,
            @Size(max = 500) String description,
            @NotNull ZoneType zoneType
    ) {}

    public record AisleRequest(
            @NotBlank @Size(max = 32) @Pattern(regexp = "^[A-Za-z0-9._-]+$") String aisleCode,
            @NotBlank @Size(max = 150) String name
    ) {}

    public record RackRequest(
            @NotBlank @Size(max = 32) @Pattern(regexp = "^[A-Za-z0-9._-]+$") String rackCode,
            @NotBlank @Size(max = 150) String name,
            @Size(max = 40) String rackType,
            @DecimalMin(value = "0.0") BigDecimal maximumCapacity,
            @Size(max = 32) String capacityUnit
    ) {}

    public record ShelfRequest(
            @NotBlank @Size(max = 32) @Pattern(regexp = "^[A-Za-z0-9._-]+$") String shelfCode,
            @NotBlank @Size(max = 150) String name,
            Integer levelNumber,
            @DecimalMin(value = "0.0") BigDecimal maximumCapacity,
            @Size(max = 32) String capacityUnit
    ) {}

    public record BinRequest(
            @NotBlank @Size(max = 32) @Pattern(regexp = "^[A-Za-z0-9._-]+$") String binCode,
            @NotBlank @Size(max = 150) String name,
            @Size(max = 64) String barcode,
            @NotNull BinType binType,
            @DecimalMin(value = "0.0") BigDecimal maximumCapacity,
            @Size(max = 32) String capacityUnit
    ) {}

    public record BinNode(
            String id, String shelfId, String warehouseId, String binCode, String locationPath,
            String name, String barcode, BinType binType, BigDecimal maximumCapacity,
            String capacityUnit, LocationStatus status
    ) {}

    public record ShelfNode(
            String id, String rackId, String shelfCode, String name, Integer levelNumber,
            BigDecimal maximumCapacity, String capacityUnit, LocationStatus status, List<BinNode> bins
    ) {}

    public record RackNode(
            String id, String aisleId, String rackCode, String name, String rackType,
            BigDecimal maximumCapacity, String capacityUnit, LocationStatus status, List<ShelfNode> shelves
    ) {}

    public record AisleNode(
            String id, String zoneId, String aisleCode, String name, LocationStatus status, List<RackNode> racks
    ) {}

    public record ZoneNode(
            String id, String warehouseId, String zoneCode, String name, String description,
            ZoneType zoneType, LocationStatus status, List<AisleNode> aisles
    ) {}

    public record WarehouseHierarchyResponse(
            WarehouseResponse warehouse,
            List<ZoneNode> zones
    ) {}
}
