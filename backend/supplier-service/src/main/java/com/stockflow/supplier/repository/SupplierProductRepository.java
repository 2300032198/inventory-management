package com.stockflow.supplier.repository;

import com.stockflow.supplier.entity.SupplierProduct;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SupplierProductRepository extends JpaRepository<SupplierProduct, String> {
    List<SupplierProduct> findBySupplierIdOrderByCreatedAtDesc(String supplierId);
    List<SupplierProduct> findByProductIdAndActiveTrue(String productId);
    Optional<SupplierProduct> findByIdAndSupplierId(String id, String supplierId);
    boolean existsBySupplierIdAndProductId(String supplierId, String productId);

    @Modifying
    @Query("UPDATE SupplierProduct sp SET sp.preferredSupplier = false WHERE sp.productId = :productId AND sp.preferredSupplier = true")
    int clearPreferredForProduct(@Param("productId") String productId);
}
