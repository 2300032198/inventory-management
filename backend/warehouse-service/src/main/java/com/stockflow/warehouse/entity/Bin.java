package com.stockflow.warehouse.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "bins")
public class Bin {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shelf_id", nullable = false)
    private Shelf shelf;

    @Column(name = "warehouse_id", nullable = false, length = 36)
    private String warehouseId;

    @Column(name = "bin_code", nullable = false, length = 32)
    private String binCode;

    @Column(name = "location_path", nullable = false, unique = true, length = 200)
    private String locationPath;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(unique = true, length = 64)
    private String barcode;

    @Enumerated(EnumType.STRING)
    @Column(name = "bin_type", nullable = false, length = 40)
    private BinType binType;

    @Column(name = "maximum_capacity", precision = 19, scale = 4)
    private BigDecimal maximumCapacity;

    @Column(name = "capacity_unit", length = 32)
    private String capacityUnit;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LocationStatus status = LocationStatus.ACTIVE;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Bin() {}

    public Bin(
            Shelf shelf, String warehouseId, String binCode, String locationPath,
            String name, String barcode, BinType binType, BigDecimal maximumCapacity, String capacityUnit
    ) {
        this.id = UUID.randomUUID().toString();
        this.shelf = shelf;
        this.warehouseId = warehouseId;
        this.binCode = binCode.trim().toUpperCase();
        this.locationPath = locationPath.trim().toUpperCase();
        this.name = name.trim();
        this.barcode = barcode == null || barcode.isBlank() ? null : barcode.trim();
        this.binType = binType;
        this.maximumCapacity = maximumCapacity;
        this.capacityUnit = capacityUnit == null || capacityUnit.isBlank() ? null : capacityUnit.trim().toUpperCase();
        this.status = LocationStatus.ACTIVE;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (this.id == null) this.id = UUID.randomUUID().toString();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() { this.updatedAt = Instant.now(); }

    public void update(String binCode, String locationPath, String name, String barcode, BinType binType,
                       BigDecimal maximumCapacity, String capacityUnit) {
        this.binCode = binCode.trim().toUpperCase();
        this.locationPath = locationPath.trim().toUpperCase();
        this.name = name.trim();
        this.barcode = barcode == null || barcode.isBlank() ? null : barcode.trim();
        this.binType = binType;
        this.maximumCapacity = maximumCapacity;
        this.capacityUnit = capacityUnit == null || capacityUnit.isBlank() ? null : capacityUnit.trim().toUpperCase();
    }

    public void setStatus(LocationStatus status) { this.status = status; }

    public String getId() { return id; }
    public Shelf getShelf() { return shelf; }
    public String getWarehouseId() { return warehouseId; }
    public String getBinCode() { return binCode; }
    public String getLocationPath() { return locationPath; }
    public String getName() { return name; }
    public String getBarcode() { return barcode; }
    public BinType getBinType() { return binType; }
    public BigDecimal getMaximumCapacity() { return maximumCapacity; }
    public String getCapacityUnit() { return capacityUnit; }
    public LocationStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
