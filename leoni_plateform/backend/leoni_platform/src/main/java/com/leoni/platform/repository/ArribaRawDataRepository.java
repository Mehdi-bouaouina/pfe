package com.leoni.platform.repository;

import com.leoni.platform.entity.ArribaRawData;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ArribaRawDataRepository extends JpaRepository<ArribaRawData, Long> {

    void deleteByYearAndPeriodLabel(Integer year, String periodLabel);

    List<ArribaRawData> findByYearAndPeriodLabelOrderByRowNumberExcelAsc(
            Integer year,
            String periodLabel
    );

    Page<ArribaRawData> findByYearAndPeriodLabelOrderByRowNumberExcelAsc(
            Integer year,
            String periodLabel,
            Pageable pageable
    );

    List<ArribaRawData> findByYearAndPeriodLabelAndSupplierNameIgnoreCase(
            Integer year,
            String periodLabel,
            String supplierName
    );
}