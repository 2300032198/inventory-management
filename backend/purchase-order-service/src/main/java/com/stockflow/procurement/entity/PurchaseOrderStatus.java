package com.stockflow.procurement.entity;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public enum PurchaseOrderStatus {
    DRAFT,
    PENDING_APPROVAL,
    CHANGES_REQUESTED,
    APPROVED,
    REJECTED,
    PARTIALLY_RECEIVED,
    FULLY_RECEIVED,
    CLOSED,
    CANCELLED;

    private static final Map<PurchaseOrderStatus, Set<PurchaseOrderStatus>> TRANSITIONS = Map.of(
            DRAFT, EnumSet.of(PENDING_APPROVAL, CANCELLED),
            PENDING_APPROVAL, EnumSet.of(APPROVED, REJECTED, CHANGES_REQUESTED, CANCELLED),
            CHANGES_REQUESTED, EnumSet.of(PENDING_APPROVAL, CANCELLED),
            APPROVED, EnumSet.of(PARTIALLY_RECEIVED, FULLY_RECEIVED, CANCELLED),
            PARTIALLY_RECEIVED, EnumSet.of(PARTIALLY_RECEIVED, FULLY_RECEIVED),
            FULLY_RECEIVED, EnumSet.of(CLOSED),
            REJECTED, EnumSet.noneOf(PurchaseOrderStatus.class),
            CLOSED, EnumSet.noneOf(PurchaseOrderStatus.class),
            CANCELLED, EnumSet.noneOf(PurchaseOrderStatus.class)
    );

    public boolean canTransitionTo(PurchaseOrderStatus target) {
        return TRANSITIONS.getOrDefault(this, Set.of()).contains(target);
    }

    public boolean isEditable() {
        return this == DRAFT || this == CHANGES_REQUESTED;
    }

    public boolean isReceivable() {
        return this == APPROVED || this == PARTIALLY_RECEIVED;
    }
}
