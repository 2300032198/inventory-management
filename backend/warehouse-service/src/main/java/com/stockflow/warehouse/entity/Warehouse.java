package com.stockflow.warehouse.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "warehouses")
public class Warehouse {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @Column(name = "warehouse_code", nullable = false, unique = true, length = 32)
    private String warehouseCode;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(length = 1000)
    private String description;

    @Column(name = "warehouse_type", nullable = false, length = 40)
    private String warehouseType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private WarehouseStatus status = WarehouseStatus.ACTIVE;

    @Column(name = "address_line_1", nullable = false, length = 255)
    private String addressLine1;

    @Column(name = "address_line_2", length = 255)
    private String addressLine2;

    @Column(nullable = false, length = 120)
    private String city;

    @Column(length = 120)
    private String state;

    @Column(name = "postal_code", length = 40)
    private String postalCode;

    @Column(name = "country_code", nullable = false, length = 2)
    private String countryCode;

    @Column(nullable = false, length = 64)
    private String timezone;

    @Column(name = "contact_name", length = 150)
    private String contactName;

    @Column(name = "contact_email", length = 255)
    private String contactEmail;

    @Column(name = "contact_phone", length = 50)
    private String contactPhone;

    @Column(name = "total_capacity", precision = 19, scale = 4)
    private BigDecimal totalCapacity;

    @Column(name = "capacity_unit", length = 32)
    private String capacityUnit;

    @Version
    private Long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "created_by", length = 36)
    private String createdBy;

    @Column(name = "updated_by", length = 36)
    private String updatedBy;

    protected Warehouse() {}

    public Warehouse(
            String warehouseCode, String name, String description, String warehouseType,
            WarehouseStatus status, String addressLine1, String addressLine2, String city,
            String state, String postalCode, String countryCode, String timezone,
            String contactName, String contactEmail, String contactPhone,
            BigDecimal totalCapacity, String capacityUnit, String actorId
    ) {
        this.id = UUID.randomUUID().toString();
        this.warehouseCode = warehouseCode.trim().toUpperCase();
        this.name = name.trim();
        this.description = norm(description);
        this.warehouseType = warehouseType.trim().toUpperCase();
        this.status = status == null ? WarehouseStatus.ACTIVE : status;
        this.addressLine1 = addressLine1.trim();
        this.addressLine2 = norm(addressLine2);
        this.city = city.trim();
        this.state = norm(state);
        this.postalCode = norm(postalCode);
        this.countryCode = countryCode.trim().toUpperCase();
        this.timezone = timezone.trim();
        this.contactName = norm(contactName);
        this.contactEmail = norm(contactEmail);
        this.contactPhone = norm(contactPhone);
        this.totalCapacity = totalCapacity;
        this.capacityUnit = norm(capacityUnit);
        this.createdBy = actorId;
        this.updatedBy = actorId;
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

    public void update(
            String warehouseCode, String name, String description, String warehouseType,
            String addressLine1, String addressLine2, String city, String state,
            String postalCode, String countryCode, String timezone,
            String contactName, String contactEmail, String contactPhone,
            BigDecimal totalCapacity, String capacityUnit, String actorId
    ) {
        this.warehouseCode = warehouseCode.trim().toUpperCase();
        this.name = name.trim();
        this.description = norm(description);
        this.warehouseType = warehouseType.trim().toUpperCase();
        this.addressLine1 = addressLine1.trim();
        this.addressLine2 = norm(addressLine2);
        this.city = city.trim();
        this.state = norm(state);
        this.postalCode = norm(postalCode);
        this.countryCode = countryCode.trim().toUpperCase();
        this.timezone = timezone.trim();
        this.contactName = norm(contactName);
        this.contactEmail = norm(contactEmail);
        this.contactPhone = norm(contactPhone);
        this.totalCapacity = totalCapacity;
        this.capacityUnit = norm(capacityUnit);
        this.updatedBy = actorId;
    }

    public void changeStatus(WarehouseStatus status, String actorId) {
        this.status = status;
        this.updatedBy = actorId;
    }

    private static String norm(String v) { return (v == null || v.isBlank()) ? null : v.trim(); }

    public String getId() { return id; }
    public String getWarehouseCode() { return warehouseCode; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getWarehouseType() { return warehouseType; }
    public WarehouseStatus getStatus() { return status; }
    public String getAddressLine1() { return addressLine1; }
    public String getAddressLine2() { return addressLine2; }
    public String getCity() { return city; }
    public String getState() { return state; }
    public String getPostalCode() { return postalCode; }
    public String getCountryCode() { return countryCode; }
    public String getTimezone() { return timezone; }
    public String getContactName() { return contactName; }
    public String getContactEmail() { return contactEmail; }
    public String getContactPhone() { return contactPhone; }
    public BigDecimal getTotalCapacity() { return totalCapacity; }
    public String getCapacityUnit() { return capacityUnit; }
    public Long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public String getCreatedBy() { return createdBy; }
    public String getUpdatedBy() { return updatedBy; }
}
