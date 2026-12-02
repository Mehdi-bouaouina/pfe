package com.leoni.platform.repository;

import com.leoni.platform.entity.CocSupplierRanking;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CocSupplierRankingRepository extends JpaRepository<CocSupplierRanking, Long> {

    void deleteByYearAndPeriodLabel(Integer year, String periodLabel);

    List<CocSupplierRanking> findByYearAndPeriodLabelOrderByRankingPositionAsc(Integer year, String periodLabel);

    Optional<CocSupplierRanking> findFirstByYearAndPeriodLabelAndSupplierNameIgnoreCase(
            Integer year,
            String periodLabel,
            String supplierName
    );
}