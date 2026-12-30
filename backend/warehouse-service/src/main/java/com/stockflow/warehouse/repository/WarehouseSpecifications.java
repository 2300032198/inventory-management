package com.stockflow.warehouse.repository;

import com.stockflow.warehouse.entity.Warehouse;
import com.stockflow.warehouse.entity.WarehouseStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class WarehouseSpecifications {

    private WarehouseSpecifications() {}

    public static Specification<Warehouse> withFilters(String search, WarehouseStatus status, String countryCode) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern),
                        cb.like(cb.lower(root.get("warehouseCode")), pattern),
                        cb.like(cb.lower(root.get("city")), pattern)
                ));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (countryCode != null && !countryCode.isBlank()) {
                predicates.add(cb.equal(cb.upper(root.get("countryCode")), countryCode.trim().toUpperCase()));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
