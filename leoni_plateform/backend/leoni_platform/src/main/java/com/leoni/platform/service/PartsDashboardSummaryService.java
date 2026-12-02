package com.leoni.platform.service;

import com.leoni.platform.dto.PartsOverviewDto;
import com.leoni.platform.entity.PartsDashboardSummary;
import com.leoni.platform.repository.PartRepository;
import com.leoni.platform.repository.PartsDashboardSummaryRepository;
import org.springframework.stereotype.Service;

@Service
public class PartsDashboardSummaryService {

    private final PartsDashboardSummaryRepository summaryRepository;
    private final PartRepository partRepository;

    public PartsDashboardSummaryService(
            PartsDashboardSummaryRepository summaryRepository,
            PartRepository partRepository
    ) {
        this.summaryRepository = summaryRepository;
        this.partRepository = partRepository;
    }

    public void refresh() {
        PartsDashboardSummary summary =
                summaryRepository.findById(1L).orElse(new PartsDashboardSummary());

        summary.setId(1L);
        summary.setTotalParts(partRepository.count());
        summary.setTotalSuppliers(partRepository.countDistinctSupplierNames());
        summary.setTotalRegions(partRepository.countDistinctRegions());
        summary.setImportedParts(partRepository.countImportedParts());

        summaryRepository.save(summary);
    }

    public PartsOverviewDto getOverview() {
        return summaryRepository.findById(1L)
                .map(s -> new PartsOverviewDto(
                        s.getTotalParts(),
                        s.getImportedParts(),
                        s.getTotalSuppliers(),
                        s.getTotalRegions()
                ))
                .orElse(new PartsOverviewDto(0L, 0L, 0L, 0L));
    }
}