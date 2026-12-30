package com.stockflow.supplier.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "suppliers")
public class Supplier {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @Column(name = "supplier_code", nullable = false, unique = true, length = 64)
    private String supplierCode;

    @Column(name = "legal_name", nullable = false, length = 200)
    private String legalName;

    @Column(name = "display_name", nullable = false, length = 200)
    private String displayName;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false, length = 255)
    private String email;

    @Column(length = 50)
    private String phone;

    @Column(length = 300)
    private String website;

    @Column(name = "tax_identifier", length = 100)
    private String taxIdentifier;

    @Column(name = "registration_identifier", unique = true, length = 100)
    private String registrationIdentifier;

    @Column(name = "payment_terms", length = 100)
    private String paymentTerms;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "lead_time_days")
    private Integer leadTimeDays;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private SupplierStatus status = SupplierStatus.ACTIVE;

    @Column(length = 2000)
    private String notes;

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

    protected Supplier() {
    }

    public Supplier(
            String supplierCode,
            String legalName,
            String displayName,
            String description,
            String email,
            String phone,
            String website,
            String taxIdentifier,
            String registrationIdentifier,
            String paymentTerms,
            String currency,
            Integer leadTimeDays,
            SupplierStatus status,
            String notes,
            String actorId
    ) {
        this.id = UUID.randomUUID().toString();
        this.supplierCode = supplierCode.trim().toUpperCase();
        this.legalName = legalName.trim();
        this.displayName = displayName.trim();
        this.description = normalize(description);
        this.email = email.trim().toLowerCase();
        this.phone = normalize(phone);
        this.website = normalize(website);
        this.taxIdentifier = normalize(taxIdentifier);
        this.registrationIdentifier = normalize(registrationIdentifier);
        this.paymentTerms = normalize(paymentTerms);
        this.currency = currency.trim().toUpperCase();
        this.leadTimeDays = leadTimeDays;
        this.status = status == null ? SupplierStatus.UNDER_REVIEW : status;
        this.notes = normalize(notes);
        this.createdBy = actorId;
        this.updatedBy = actorId;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (this.id == null) {
            this.id = UUID.randomUUID().toString();
        }
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public void updateDetails(
            String supplierCode,
            String legalName,
            String displayName,
            String description,
            String email,
            String phone,
            String website,
            String taxIdentifier,
            String registrationIdentifier,
            String paymentTerms,
            String currency,
            Integer leadTimeDays,
            String notes,
            String actorId
    ) {
        this.supplierCode = supplierCode.trim().toUpperCase();
        this.legalName = legalName.trim();
        this.displayName = displayName.trim();
        this.description = normalize(description);
        this.email = email.trim().toLowerCase();
        this.phone = normalize(phone);
        this.website = normalize(website);
        this.taxIdentifier = normalize(taxIdentifier);
        this.registrationIdentifier = normalize(registrationIdentifier);
        this.paymentTerms = normalize(paymentTerms);
        this.currency = currency.trim().toUpperCase();
        this.leadTimeDays = leadTimeDays;
        this.notes = normalize(notes);
        this.updatedBy = actorId;
    }

    public void changeStatus(SupplierStatus target, String actorId) {
        this.status = target;
        this.updatedBy = actorId;
    }

    private static String normalize(String v) {
        return (v == null || v.isBlank()) ? null : v.trim();
    }

    public String getId() { return id; }
    public String getSupplierCode() { return supplierCode; }
    public String getLegalName() { return legalName; }
    public String getDisplayName() { return displayName; }
    public String getDescription() { return description; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getWebsite() { return website; }
    public String getTaxIdentifier() { return taxIdentifier; }
    public String getRegistrationIdentifier() { return registrationIdentifier; }
    public String getPaymentTerms() { return paymentTerms; }
    public String getCurrency() { return currency; }
    public Integer getLeadTimeDays() { return leadTimeDays; }
    public SupplierStatus getStatus() { return status; }
    public String getNotes() { return notes; }
    public Long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public String getCreatedBy() { return createdBy; }
    public String getUpdatedBy() { return updatedBy; }
}
