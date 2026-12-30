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

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "zones")
public class Zone {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "warehouse_id", nullable = false)
    private Warehouse warehouse;

    @Column(name = "zone_code", nullable = false, length = 32)
    private String zoneCode;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "zone_type", nullable = false, length = 40)
    private ZoneType zoneType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LocationStatus status = LocationStatus.ACTIVE;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Zone() {}

    public Zone(Warehouse warehouse, String zoneCode, String name, String description, ZoneType zoneType) {
        this.id = UUID.randomUUID().toString();
        this.warehouse = warehouse;
        this.zoneCode = zoneCode.trim().toUpperCase();
        this.name = name.trim();
        this.description = description == null || description.isBlank() ? null : description.trim();
        this.zoneType = zoneType;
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

    public void update(String zoneCode, String name, String description, ZoneType zoneType) {
        this.zoneCode = zoneCode.trim().toUpperCase();
        this.name = name.trim();
        this.description = description == null || description.isBlank() ? null : description.trim();
        this.zoneType = zoneType;
    }

    public void setStatus(LocationStatus status) { this.status = status; }

    public String getId() { return id; }
    public Warehouse getWarehouse() { return warehouse; }
    public String getZoneCode() { return zoneCode; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public ZoneType getZoneType() { return zoneType; }
    public LocationStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
