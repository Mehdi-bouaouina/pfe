package com.leoni.platform.service;

import com.leoni.platform.dto.*;
import com.leoni.platform.entity.*;
import com.leoni.platform.repository.MetalAccountSummaryRepository;
import com.leoni.platform.repository.MetalDetailRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class MetalDetailService {

    private final MetalDetailRepository metalDetailRepository;
    private final MetalAccountSummaryRepository metalAccountSummaryRepository;

    public MetalDetailService(
            MetalDetailRepository metalDetailRepository,
            MetalAccountSummaryRepository metalAccountSummaryRepository
    ) {
        this.metalDetailRepository = metalDetailRepository;
        this.metalAccountSummaryRepository = metalAccountSummaryRepository;
    }

    public List<MetalDetail> getAll() {
        return Collections.emptyList();
    }

    public List<MetalDetail> getByPartId(Long partId) {
        return metalDetailRepository.findByPart_Id(partId);
    }

    public List<MetalDetail> getByPartNumber(String partNumber) {
        return metalDetailRepository.findByPart_PartNumberOrderByMetalNameAscSourceTypeAsc(partNumber);
    }

    public MetalDetail save(MetalDetail metalDetail) {
        return metalDetailRepository.save(metalDetail);
    }

    public void delete(Long id) {
        metalDetailRepository.deleteById(id);
    }

    public Double getTotalTechnicalWeight() {
        Double total = metalDetailRepository.sumWeightBySourceType(SourceType.TECHNICAL);
        return total != null ? total : 0.0;
    }

    public Double getTotalCommercialWeight() {
        Double total = metalDetailRepository.sumWeightBySourceType(SourceType.COMMERCIAL);
        return total != null ? total : 0.0;
    }

    public Double getWeightByMetalAndSource(String metalName, SourceType sourceType) {
        Double total = metalDetailRepository.sumWeightByMetalAndSourceType(metalName, sourceType);
        return total != null ? total : 0.0;
    }

    public MetalsOverviewDto getOverview() {
        Long totalMetals = metalDetailRepository.countDistinctMetalNamesFast();
        Long totalRows = metalDetailRepository.countMetalRowsFast();

        Long totalAccounts = metalAccountSummaryRepository.countDistinctAccountsBySourceType(
                SourceType.COMMERCIAL
        );

        Double totalSapWeight = metalAccountSummaryRepository.sumTotalWeightBySourceType(
                SourceType.COMMERCIAL
        );

        MetalsOverviewDto dto = new MetalsOverviewDto();
        dto.setTotalMetals(totalMetals != null ? totalMetals.intValue() : 0);
        dto.setTotalAccounts(totalAccounts != null ? totalAccounts.intValue() : 0);
        dto.setTotalSapWeight(totalSapWeight != null ? totalSapWeight : 0.0);
        dto.setTotalImportedMetalRows(totalRows != null ? totalRows.intValue() : 0);
        dto.setTopAccount("-");

        return dto;
    }

    public List<MetalSummaryDto> getMetalSummaries() {
        return metalDetailRepository.getMetalSummariesFast();
    }

    public List<MetalAccountWeightDto> getWeightByAccount(String metalName) {
        return getWeightByAccountAndSourceType(metalName, SourceType.COMMERCIAL);
    }

    public List<MetalAccountWeightDto> getTechnicalWeightByAccount(String metalName) {
        return getWeightByAccountAndSourceType(metalName, SourceType.TECHNICAL);
    }

    public List<MetalAccountWeightDto> getCommercialWeightByAccount(String metalName) {
        return getWeightByAccountAndSourceType(metalName, SourceType.COMMERCIAL);
    }

    public List<MetalAccountWeightDto> getWeightByAccountAndSourceType(String metalName, SourceType sourceType) {
        List<MetalAccountSummary> rows =
                metalAccountSummaryRepository.findByMetalNameIgnoreCaseAndSourceTypeOrderByAccountNameAsc(
                        metalName,
                        sourceType
                );

        return rows.stream()
                .filter(row -> row.getAccountName() != null && !row.getAccountName().isBlank())
                .collect(Collectors.groupingBy(
                        row -> row.getAccountName().trim().toUpperCase(),
                        TreeMap::new,
                        Collectors.summingDouble(row -> row.getTotalWeight() != null ? row.getTotalWeight() : 0.0)
                ))
                .entrySet()
                .stream()
                .map(entry -> new MetalAccountWeightDto(entry.getKey(), entry.getValue()))
                .collect(Collectors.toList());
    }

    public List<MetalAccountPercentageDto> getPercentageByAccount(String metalName) {
        List<MetalAccountWeightDto> weights = getWeightByAccountAndSourceType(metalName, SourceType.COMMERCIAL);

        double total = weights.stream()
                .mapToDouble(item -> item.getTotalWeight() != null ? item.getTotalWeight() : 0.0)
                .sum();

        if (total <= 0) {
            return new ArrayList<>();
        }

        return weights.stream()
                .map(item -> new MetalAccountPercentageDto(
                        item.getAccountName(),
                        (item.getTotalWeight() * 100.0) / total
                ))
                .collect(Collectors.toList());
    }
    public List<String> getDistinctRegions() {
        return metalDetailRepository.findDistinctRegions();
    }

    public List<String> getDistinctMotherCompanies() {
        return metalDetailRepository.findDistinctMotherCompanies();
    }

    public Page<MetalDetailResponseDto> searchMetalRows(
            int page,
            int size,
            String search,
            String metalName,
            String plant,
            String region,
            String supplier,
            String category,
            String account,
            String materialGroup,
            SourceType sourceType
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 5), 50);

        PageRequest pageable = PageRequest.of(safePage, safeSize + 1);

        List<MetalDetailResponseDto> rows = metalDetailRepository.searchMetalRowsSimpleFast(
                search,
                metalName,
                region,
                sourceType,
                pageable
        );

        boolean hasNext = rows.size() > safeSize;

        if (hasNext) {
            rows = rows.subList(0, safeSize);
        }

        long fakeTotal = ((long) safePage * safeSize) + rows.size() + (hasNext ? 1 : 0);

        return new org.springframework.data.domain.PageImpl<>(
                rows,
                PageRequest.of(safePage, safeSize),
                fakeTotal
        );
    }
}