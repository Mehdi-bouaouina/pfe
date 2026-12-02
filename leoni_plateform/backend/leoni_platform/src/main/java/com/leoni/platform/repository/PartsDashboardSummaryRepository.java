package com.leoni.platform.repository;

import com.leoni.platform.entity.PartsDashboardSummary;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PartsDashboardSummaryRepository
        extends JpaRepository<PartsDashboardSummary, Long> {
}