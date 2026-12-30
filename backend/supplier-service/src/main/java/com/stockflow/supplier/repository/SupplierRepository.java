package com.stockflow.supplier.repository;

import com.stockflow.supplier.entity.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface SupplierRepository extends JpaRepository<Supplier, String>, JpaSpecificationExecutor<Supplier> {
    Optional<Supplier> findBySupplierCodeIgnoreCase(String supplierCode);
    boolean existsBySupplierCodeIgnoreCase(String supplierCode);
    boolean existsBySupplierCodeIgnoreCaseAndIdNot(String supplierCode, String id);
    boolean existsByRegistrationIdentifier(String registrationIdentifier);
    boolean existsByRegistrationIdentifierAndIdNot(String registrationIdentifier, String id);
}
