package com.stockflow.supplier.entity;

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
@Table(name = "supplier_addresses")
public class SupplierAddress {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_id", nullable = false)
    private Supplier supplier;

    @Enumerated(EnumType.STRING)
    @Column(name = "address_type", nullable = false, length = 32)
    private AddressType addressType;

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

    @Column(name = "is_primary", nullable = false)
    private boolean primary;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected SupplierAddress() {
    }

    public SupplierAddress(
            Supplier supplier,
            AddressType addressType,
            String addressLine1,
            String addressLine2,
            String city,
            String state,
            String postalCode,
            String countryCode,
            boolean primary
    ) {
        this.id = UUID.randomUUID().toString();
        this.supplier = supplier;
        this.addressType = addressType;
        this.addressLine1 = addressLine1.trim();
        this.addressLine2 = normalize(addressLine2);
        this.city = city.trim();
        this.state = normalize(state);
        this.postalCode = normalize(postalCode);
        this.countryCode = countryCode.trim().toUpperCase();
        this.primary = primary;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (this.id == null) this.id = UUID.randomUUID().toString();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public void update(
            AddressType addressType,
            String addressLine1,
            String addressLine2,
            String city,
            String state,
            String postalCode,
            String countryCode,
            boolean primary
    ) {
        this.addressType = addressType;
        this.addressLine1 = addressLine1.trim();
        this.addressLine2 = normalize(addressLine2);
        this.city = city.trim();
        this.state = normalize(state);
        this.postalCode = normalize(postalCode);
        this.countryCode = countryCode.trim().toUpperCase();
        this.primary = primary;
    }

    public void setPrimary(boolean primary) {
        this.primary = primary;
    }

    private static String normalize(String v) {
        return (v == null || v.isBlank()) ? null : v.trim();
    }

    public String getId() { return id; }
    public Supplier getSupplier() { return supplier; }
    public AddressType getAddressType() { return addressType; }
    public String getAddressLine1() { return addressLine1; }
    public String getAddressLine2() { return addressLine2; }
    public String getCity() { return city; }
    public String getState() { return state; }
    public String getPostalCode() { return postalCode; }
    public String getCountryCode() { return countryCode; }
    public boolean isPrimary() { return primary; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
