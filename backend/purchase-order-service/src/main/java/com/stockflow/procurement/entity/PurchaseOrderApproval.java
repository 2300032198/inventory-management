package com.stockflow.procurement.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "purchase_order_approvals")
public class PurchaseOrderApproval {

    @Id
    @Column(length = 36, nullable = false, updatable = false)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "purchase_order_id", nullable = false)
    private PurchaseOrder purchaseOrder;

    @Column(name = "approver_id", nullable = false, length = 36)
    private String approverId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ApprovalDecision decision;

    @Column(length = 1000)
    private String comments;

    @Column(name = "approval_sequence", nullable = false)
    private int approvalSequence;

    @Column(name = "po_version", nullable = false)
    private long poVersion;

    @Column(name = "decided_at", nullable = false, updatable = false)
    private Instant decidedAt;

    protected PurchaseOrderApproval() {}

    public PurchaseOrderApproval(PurchaseOrder po, String approverId, ApprovalDecision decision,
                                 String comments, int approvalSequence, long poVersion) {
        this.id = UUID.randomUUID().toString();
        this.purchaseOrder = po;
        this.approverId = approverId;
        this.decision = decision;
        this.comments = comments;
        this.approvalSequence = approvalSequence;
        this.poVersion = poVersion;
        this.decidedAt = Instant.now();
    }

    @PrePersist
    void onCreate() {
        if (this.id == null) this.id = UUID.randomUUID().toString();
        if (this.decidedAt == null) this.decidedAt = Instant.now();
    }

    public String getId() { return id; }
    public PurchaseOrder getPurchaseOrder() { return purchaseOrder; }
    public String getApproverId() { return approverId; }
    public ApprovalDecision getDecision() { return decision; }
    public String getComments() { return comments; }
    public int getApprovalSequence() { return approvalSequence; }
    public long getPoVersion() { return poVersion; }
    public Instant getDecidedAt() { return decidedAt; }
}
