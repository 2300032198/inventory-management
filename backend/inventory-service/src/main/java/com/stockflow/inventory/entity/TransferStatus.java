package com.stockflow.inventory.entity;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public enum TransferStatus {
    DRAFT,
    REQUESTED,
    APPROVED,
    IN_TRANSIT,
    PARTIALLY_RECEIVED,
    COMPLETED,
    CANCELLED,
    REJECTED;

    private static final Map<TransferStatus, Set<TransferStatus>> TRANSITIONS = Map.of(
            DRAFT, EnumSet.of(REQUESTED, APPROVED, CANCELLED),
            REQUESTED, EnumSet.of(APPROVED, REJECTED, CANCELLED),
            APPROVED, EnumSet.of(IN_TRANSIT, CANCELLED),
            IN_TRANSIT, EnumSet.of(PARTIALLY_RECEIVED, COMPLETED),
            PARTIALLY_RECEIVED, EnumSet.of(PARTIALLY_RECEIVED, COMPLETED),
            COMPLETED, EnumSet.noneOf(TransferStatus.class),
            CANCELLED, EnumSet.noneOf(TransferStatus.class),
            REJECTED, EnumSet.noneOf(TransferStatus.class)
    );

    public boolean canTransitionTo(TransferStatus next) {
        return TRANSITIONS.getOrDefault(this, Set.of()).contains(next);
    }
}
