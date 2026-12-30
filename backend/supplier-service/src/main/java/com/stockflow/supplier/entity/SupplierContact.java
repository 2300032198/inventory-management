package com.stockflow.supplier.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "supplier_contacts")
public class SupplierContact {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_id", nullable = false)
    private Supplier supplier;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 120)
    private String designation;

    @Column(nullable = false, length = 255)
    private String email;

    @Column(length = 50)
    private String phone;

    @Column(name = "primary_contact", nullable = false)
    private boolean primaryContact;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected SupplierContact() {
    }

    public SupplierContact(
            Supplier supplier,
            String name,
            String designation,
            String email,
            String phone,
            boolean primaryContact
    ) {
        this.id = UUID.randomUUID().toString();
        this.supplier = supplier;
        this.name = name.trim();
        this.designation = normalize(designation);
        this.email = email.trim().toLowerCase();
        this.phone = normalize(phone);
        this.primaryContact = primaryContact;
        this.active = true;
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

    public void update(String name, String designation, String email, String phone, boolean primaryContact, Boolean active) {
        this.name = name.trim();
        this.designation = normalize(designation);
        this.email = email.trim().toLowerCase();
        this.phone = normalize(phone);
        this.primaryContact = primaryContact;
        if (active != null) this.active = active;
    }

    public void setPrimaryContact(boolean primaryContact) {
        this.primaryContact = primaryContact;
    }

    public void deactivate() {
        this.active = false;
        this.primaryContact = false;
    }

    private static String normalize(String v) {
        return (v == null || v.isBlank()) ? null : v.trim();
    }

    public String getId() { return id; }
    public Supplier getSupplier() { return supplier; }
    public String getName() { return name; }
    public String getDesignation() { return designation; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public boolean isPrimaryContact() { return primaryContact; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
