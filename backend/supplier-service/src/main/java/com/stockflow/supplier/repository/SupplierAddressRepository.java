package com.stockflow.supplier.repository;

import com.stockflow.supplier.entity.AddressType;
import com.stockflow.supplier.entity.SupplierAddress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SupplierAddressRepository extends JpaRepository<SupplierAddress, String> {
    List<SupplierAddress> findBySupplierIdOrderByAddressTypeAscCreatedAtAsc(String supplierId);
    Optional<SupplierAddress> findByIdAndSupplierId(String id, String supplierId);

    @Modifying
    @Query("UPDATE SupplierAddress a SET a.primary = false WHERE a.supplier.id = :supplierId AND a.addressType = :type AND a.primary = true")
    int clearPrimaryForType(@Param("supplierId") String supplierId, @Param("type") AddressType type);
}
