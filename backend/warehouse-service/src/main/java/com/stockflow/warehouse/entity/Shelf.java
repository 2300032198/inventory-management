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
@Table(name = "shelves")
public class Shelf {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rack_id", nullable = false)
    private Rack rack;

    @Column(name = "shelf_code", nullable = false, length = 32)
    private String shelfCode;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(name = "level_number")
    private Integer levelNumber;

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

    protected Shelf() {}

    public Shelf(Rack rack, String shelfCode, String name, Integer levelNumber, BigDecimal maximumCapacity, String capacityUnit) {
        this.id = UUID.randomUUID().toString();
        this.rack = rack;
        this.shelfCode = shelfCode.trim().toUpperCase();
        this.name = name.trim();
        this.levelNumber = levelNumber;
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

    public void update(String shelfCode, String name, Integer levelNumber, BigDecimal maximumCapacity, String capacityUnit) {
        this.shelfCode = shelfCode.trim().toUpperCase();
        this.name = name.trim();
        this.levelNumber = levelNumber;
        this.maximumCapacity = maximumCapacity;
        this.capacityUnit = capacityUnit == null || capacityUnit.isBlank() ? null : capacityUnit.trim().toUpperCase();
    }

    public void setStatus(LocationStatus status) { this.status = status; }

    public String getId() { return id; }
    public Rack getRack() { return rack; }
    public String getShelfCode() { return shelfCode; }
    public String getName() { return name; }
    public Integer getLevelNumber() { return levelNumber; }
    public BigDecimal getMaximumCapacity() { return maximumCapacity; }
    public String getCapacityUnit() { return capacityUnit; }
    public LocationStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
