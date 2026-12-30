package com.stockflow.inventory.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "inventory_reconciliations")
public class InventoryReconciliation {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @Column(nullable = false, length = 32)
    private String scope;

    @Column(name = "scope_id", length = 36)
    private String scopeId;

    @Column(nullable = false, length = 32)
    private String status;

    @Column(name = "mismatch_count", nullable = false)
    private int mismatchCount;

    @Column(name = "details_json", columnDefinition = "TEXT")
    private String detailsJson;

    @Column(name = "initiated_by", length = 36)
    private String initiatedBy;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    protected InventoryReconciliation() {}

    public InventoryReconciliation(String scope, String scopeId, String initiatedBy) {
        this.id = UUID.randomUUID().toString();
        this.scope = scope;
        this.scopeId = scopeId;
        this.status = "RUNNING";
        this.initiatedBy = initiatedBy;
        this.startedAt = Instant.now();
    }

    public void complete(int mismatchCount, String detailsJson) {
        this.status = mismatchCount == 0 ? "MATCHED" : "MISMATCH_DETECTED";
        this.mismatchCount = mismatchCount;
        this.detailsJson = detailsJson;
        this.completedAt = Instant.now();
    }

    public String getId() { return id; }
    public String getScope() { return scope; }
    public String getScopeId() { return scopeId; }
    public String getStatus() { return status; }
    public int getMismatchCount() { return mismatchCount; }
    public String getDetailsJson() { return detailsJson; }
    public String getInitiatedBy() { return initiatedBy; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getCompletedAt() { return completedAt; }
}
