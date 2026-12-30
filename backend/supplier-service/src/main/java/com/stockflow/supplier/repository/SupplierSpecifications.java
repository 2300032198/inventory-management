package com.stockflow.supplier.repository;

import com.stockflow.supplier.entity.Supplier;
import com.stockflow.supplier.entity.SupplierAddress;
import com.stockflow.supplier.entity.SupplierStatus;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class SupplierSpecifications {

    private SupplierSpecifications() {
    }

    public static Specification<Supplier> withFilters(String search, SupplierStatus status, String countryCode) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("displayName")), pattern),
                        cb.like(cb.lower(root.get("legalName")), pattern),
                        cb.like(cb.lower(root.get("supplierCode")), pattern),
                        cb.like(cb.lower(root.get("email")), pattern)
                ));
            }

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }

            if (countryCode != null && !countryCode.isBlank()) {
                Subquery<String> sub = query.subquery(String.class);
                Root<SupplierAddress> addr = sub.from(SupplierAddress.class);
                sub.select(addr.get("supplier").get("id"))
                        .where(
                                cb.equal(addr.get("supplier").get("id"), root.get("id")),
                                cb.equal(cb.upper(addr.get("countryCode")), countryCode.trim().toUpperCase())
                        );
                predicates.add(cb.exists(sub));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
