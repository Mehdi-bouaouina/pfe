package com.leoni.platform.repository;

import com.leoni.platform.entity.SupplierSustainability;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SupplierSustainabilityRepository extends JpaRepository<SupplierSustainability, Long> {

    void deleteByYearAndPeriodLabel(Integer year, String periodLabel);

    List<SupplierSustainability> findByYearAndPeriodLabelOrderBySupplierNameAsc(
            Integer year,
            String periodLabel
    );

    long countByYearAndPeriodLabel(
            Integer year,
            String periodLabel
    );

    long countByYearAndPeriodLabelAndSustainabilityLevel(
            Integer year,
            String periodLabel,
            String sustainabilityLevel
    );

    Optional<SupplierSustainability> findFirstByYearAndPeriodLabelAndSupplierNameIgnoreCase(
            Integer year,
            String periodLabel,
            String supplierName
    );
}