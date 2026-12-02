package com.leoni.platform.service;

import com.leoni.platform.dto.PartResponseDto;
import com.leoni.platform.entity.FileType;
import com.leoni.platform.entity.Part;
import com.leoni.platform.repository.PartRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import com.leoni.platform.dto.PartsOverviewDto;
import java.util.List;


@Service
public class PartService {

    private final PartRepository partRepository;
    private final PartsDashboardSummaryService partsDashboardSummaryService;

    public PartService(
            PartRepository partRepository,
            PartsDashboardSummaryService partsDashboardSummaryService
    ) {
        this.partRepository = partRepository;
        this.partsDashboardSummaryService = partsDashboardSummaryService;
    }
    public Page<PartResponseDto> getAllParts(
            int page,
            int size,
            String search,
            String plant,
            FileType fileType,
            String region,
            String account,
            String supplierName,
            String category
    ) {
        return partRepository.searchParts(
                search,
                plant,
                fileType,
                region,
                account,
                supplierName,
                category,
                PageRequest.of(page, size)
        );
    }
    public Long getSuppliersCount() {
        return partRepository.countDistinctSupplierNames();
    }
    public PartsOverviewDto getOverview() {
        return partsDashboardSummaryService.getOverview();
    }

    public Long getRegionsCount() {
        return partRepository.countDistinctRegions();
    }

    public Page<PartResponseDto> getPartsByFileType(FileType fileType, int page, int size) {
        return partRepository.searchParts(
                null,
                null,
                fileType,
                null,
                null,
                null,
                null,
                PageRequest.of(page, size)
        );
    }

    public Part savePart(Part part) {
        return partRepository.save(part);
    }

    public void deletePart(Long id) {
        partRepository.deleteById(id);
    }

    public long countByFileType(FileType fileType) {
        return partRepository.countByFileType(fileType);
    }

    public List<String> getPlants() {
        return partRepository.findDistinctPlants();
    }

    public List<String> getRegions() {
        return partRepository.findDistinctRegions();
    }

    public List<String> getAccounts() {
        return partRepository.findDistinctAccounts();
    }

    public List<String> getSupplierNames() {
        return partRepository.findDistinctSupplierNames();
    }

    public List<String> getCategories() {
        return partRepository.findDistinctCategories();
    }

}