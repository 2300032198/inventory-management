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
@Table(name = "racks")
public class Rack {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "aisle_id", nullable = false)
    private Aisle aisle;

    @Column(name = "rack_code", nullable = false, length = 32)
    private String rackCode;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(name = "rack_type", length = 40)
    private String rackType;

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

    protected Rack() {}

    public Rack(Aisle aisle, String rackCode, String name, String rackType, BigDecimal maximumCapacity, String capacityUnit) {
        this.id = UUID.randomUUID().toString();
        this.aisle = aisle;
        this.rackCode = rackCode.trim().toUpperCase();
        this.name = name.trim();
        this.rackType = rackType == null || rackType.isBlank() ? null : rackType.trim().toUpperCase();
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

    public void update(String rackCode, String name, String rackType, BigDecimal maximumCapacity, String capacityUnit) {
        this.rackCode = rackCode.trim().toUpperCase();
        this.name = name.trim();
        this.rackType = rackType == null || rackType.isBlank() ? null : rackType.trim().toUpperCase();
        this.maximumCapacity = maximumCapacity;
        this.capacityUnit = capacityUnit == null || capacityUnit.isBlank() ? null : capacityUnit.trim().toUpperCase();
    }

    public void setStatus(LocationStatus status) { this.status = status; }

    public String getId() { return id; }
    public Aisle getAisle() { return aisle; }
    public String getRackCode() { return rackCode; }
    public String getName() { return name; }
    public String getRackType() { return rackType; }
    public BigDecimal getMaximumCapacity() { return maximumCapacity; }
    public String getCapacityUnit() { return capacityUnit; }
    public LocationStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
