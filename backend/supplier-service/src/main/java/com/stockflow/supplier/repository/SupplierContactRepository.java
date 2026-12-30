package com.stockflow.supplier.repository;

import com.stockflow.supplier.entity.SupplierContact;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SupplierContactRepository extends JpaRepository<SupplierContact, String> {
    List<SupplierContact> findBySupplierIdOrderByPrimaryContactDescNameAsc(String supplierId);
    Optional<SupplierContact> findByIdAndSupplierId(String id, String supplierId);

    @Modifying
    @Query("UPDATE SupplierContact c SET c.primaryContact = false WHERE c.supplier.id = :supplierId AND c.primaryContact = true")
    int clearPrimaryForSupplier(@Param("supplierId") String supplierId);
}
