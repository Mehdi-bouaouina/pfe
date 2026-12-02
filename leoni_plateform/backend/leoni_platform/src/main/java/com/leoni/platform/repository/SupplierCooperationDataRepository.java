package com.leoni.platform.repository;

import com.leoni.platform.entity.SupplierCooperationData;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SupplierCooperationDataRepository extends JpaRepository<SupplierCooperationData, Long> {

    void deleteByYearAndPeriodLabel(Integer year, String periodLabel);

    List<SupplierCooperationData> findByYearAndPeriodLabelAndSupplierNameIgnoreCase(
            Integer year,
            String periodLabel,
            String supplierName
    );
}