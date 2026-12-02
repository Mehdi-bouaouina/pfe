package com.leoni.platform.repository;

import com.leoni.platform.entity.CocReportOverview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CocReportOverviewRepository extends JpaRepository<CocReportOverview, Long> {

    void deleteByYearAndPeriodLabel(Integer year, String periodLabel);

    Optional<CocReportOverview> findFirstByYearAndPeriodLabelOrderByIdDesc(Integer year, String periodLabel);
}