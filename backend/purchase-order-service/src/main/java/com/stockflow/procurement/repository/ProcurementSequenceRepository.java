package com.stockflow.procurement.repository;

import com.stockflow.procurement.entity.ProcurementSequence;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ProcurementSequenceRepository extends JpaRepository<ProcurementSequence, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM ProcurementSequence s WHERE s.sequenceName = :name")
    Optional<ProcurementSequence> findByNameForUpdate(@Param("name") String name);
}
