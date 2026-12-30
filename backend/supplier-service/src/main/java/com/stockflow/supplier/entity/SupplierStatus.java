package com.stockflow.supplier.entity;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public enum SupplierStatus {
    UNDER_REVIEW,
    ACTIVE,
    SUSPENDED,
    INACTIVE;

    private static final Map<SupplierStatus, Set<SupplierStatus>> ALLOWED_TRANSITIONS = Map.of(
            UNDER_REVIEW, EnumSet.of(ACTIVE, INACTIVE, SUSPENDED),
            ACTIVE, EnumSet.of(SUSPENDED, INACTIVE, UNDER_REVIEW),
            SUSPENDED, EnumSet.of(ACTIVE, UNDER_REVIEW, INACTIVE),
            INACTIVE, EnumSet.of(UNDER_REVIEW, ACTIVE)
    );

    public boolean canTransitionTo(SupplierStatus target) {
        if (this == target) {
            return true;
        }
        return ALLOWED_TRANSITIONS.getOrDefault(this, Set.of()).contains(target);
    }

    public boolean isEligibleForProcurement() {
        return this == ACTIVE;
    }
}
