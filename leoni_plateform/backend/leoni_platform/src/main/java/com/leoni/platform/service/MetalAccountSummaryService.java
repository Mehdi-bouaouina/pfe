package com.leoni.platform.service;

import com.leoni.platform.dto.MetalAccountComparisonRowDto;
import com.leoni.platform.dto.MetalAccountPercentageDto;
import com.leoni.platform.dto.MetalAccountWeightDto;
import com.leoni.platform.entity.MetalAccountSummary;
import com.leoni.platform.entity.SourceType;
import com.leoni.platform.repository.MetalAccountSummaryRepository;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class MetalAccountSummaryService {

    private final MetalAccountSummaryRepository metalAccountSummaryRepository;

    public MetalAccountSummaryService(MetalAccountSummaryRepository metalAccountSummaryRepository) {
        this.metalAccountSummaryRepository = metalAccountSummaryRepository;
    }

    public List<MetalAccountWeightDto> getWeightByAccount(String metalName) {
        return getWeightByAccountAndSourceType(metalName, SourceType.COMMERCIAL);
    }

    public List<MetalAccountWeightDto> getWeightByAccountAndSourceType(String metalName, SourceType sourceType) {
        String normalizedMetal = normalizeMetal(metalName);

        List<MetalAccountSummary> rows =
                metalAccountSummaryRepository.findByMetalNameIgnoreCaseAndSourceTypeOrderByAccountNameAsc(
                        normalizedMetal,
                        sourceType
                );

        Map<String, Double> accountTotals = new LinkedHashMap<>();

        for (MetalAccountSummary row : rows) {
            String account = normalizeAccount(row.getAccountName());
            Double weight = row.getTotalWeight() != null ? row.getTotalWeight() : 0.0;

            accountTotals.put(account, accountTotals.getOrDefault(account, 0.0) + weight);
        }

        List<MetalAccountWeightDto> result = new ArrayList<>();

        for (Map.Entry<String, Double> entry : accountTotals.entrySet()) {
            result.add(new MetalAccountWeightDto(entry.getKey(), entry.getValue()));
        }

        return result;
    }

    public List<MetalAccountPercentageDto> getPercentageByAccount(String metalName) {
        List<MetalAccountWeightDto> weights = getWeightByAccount(metalName);

        double total = 0.0;
        for (MetalAccountWeightDto item : weights) {
            total += item.getTotalWeight() != null ? item.getTotalWeight() : 0.0;
        }

        List<MetalAccountPercentageDto> result = new ArrayList<>();

        for (MetalAccountWeightDto item : weights) {
            double weight = item.getTotalWeight() != null ? item.getTotalWeight() : 0.0;
            double percentage = total > 0 ? (weight * 100.0) / total : 0.0;

            result.add(new MetalAccountPercentageDto(item.getAccountName(), percentage));
        }

        return result;
    }

    public List<MetalAccountComparisonRowDto> getComparisonByMetal(String metalName, Integer periodMonth, Integer periodYear) {
        String normalizedMetal = normalizeMetal(metalName);

        List<MetalAccountSummary> technicalRows =
                metalAccountSummaryRepository.findByMetalNameIgnoreCaseAndSourceTypeAndPeriodMonthAndPeriodYearOrderByAccountNameAsc(
                        normalizedMetal,
                        SourceType.TECHNICAL,
                        periodMonth,
                        periodYear
                );

        List<MetalAccountSummary> commercialRows =
                metalAccountSummaryRepository.findByMetalNameIgnoreCaseAndSourceTypeAndPeriodMonthAndPeriodYearOrderByAccountNameAsc(
                        normalizedMetal,
                        SourceType.COMMERCIAL,
                        periodMonth,
                        periodYear
                );

        Map<String, Double> technicalMap = new LinkedHashMap<>();
        Map<String, Double> commercialMap = new LinkedHashMap<>();

        for (MetalAccountSummary row : technicalRows) {
            technicalMap.put(normalizeAccount(row.getAccountName()), row.getTotalWeight() != null ? row.getTotalWeight() : 0.0);
        }

        for (MetalAccountSummary row : commercialRows) {
            commercialMap.put(normalizeAccount(row.getAccountName()), row.getTotalWeight() != null ? row.getTotalWeight() : 0.0);
        }

        Map<String, Boolean> allAccounts = new LinkedHashMap<>();

        for (String account : technicalMap.keySet()) {
            allAccounts.put(account, true);
        }

        for (String account : commercialMap.keySet()) {
            allAccounts.put(account, true);
        }

        List<MetalAccountComparisonRowDto> result = new ArrayList<>();

        for (String account : allAccounts.keySet()) {
            double technical = technicalMap.getOrDefault(account, 0.0);
            double commercial = commercialMap.getOrDefault(account, 0.0);
            double difference = technical - commercial;

            result.add(new MetalAccountComparisonRowDto(account, technical, commercial, difference));
        }

        return result;
    }

    public Double getTotalByMetalAndSource(String metalName, SourceType sourceType, Integer periodMonth, Integer periodYear) {
        String normalizedMetal = normalizeMetal(metalName);

        List<MetalAccountSummary> rows =
                metalAccountSummaryRepository.findByMetalNameIgnoreCaseAndSourceTypeAndPeriodMonthAndPeriodYearOrderByAccountNameAsc(
                        normalizedMetal,
                        sourceType,
                        periodMonth,
                        periodYear
                );

        double total = 0.0;

        for (MetalAccountSummary row : rows) {
            total += row.getTotalWeight() != null ? row.getTotalWeight() : 0.0;
        }

        return total;
    }

    private String normalizeAccount(String accountName) {
        if (accountName == null || accountName.trim().isEmpty()) {
            return "UNKNOWN";
        }

        return accountName.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizeMetal(String metalName) {
        if (metalName == null || metalName.trim().isEmpty()) {
            throw new RuntimeException("Metal name is required");
        }

        String value = metalName.trim().toUpperCase(Locale.ROOT);

        if (value.equals("AL") || value.equals("ALUMINUM")) {
            return "ALUMINIUM";
        }

        if (value.equals("TIN")) {
            return "SN";
        }

        return value;
    }
    public Long getGlobalCommercialAccountsCount() {

        return metalAccountSummaryRepository
                .countDistinctAccountsBySourceType(SourceType.COMMERCIAL);
    }
}