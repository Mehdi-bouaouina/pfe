package com.leoni.platform.repository;

import com.leoni.platform.entity.SupplierPcfData;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SupplierPcfDataRepository extends JpaRepository<SupplierPcfData, Long> {

    void deleteByYearAndPeriodLabel(Integer year, String periodLabel);

    List<SupplierPcfData> findByYearAndPeriodLabelAndSupplierNameIgnoreCase(
            Integer year,
            String periodLabel,
            String supplierName
    );
}