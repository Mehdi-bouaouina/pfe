package com.leoni.platform.service;

import com.leoni.platform.dto.PartMetalComparisonDto;
import com.leoni.platform.dto.PartMetalComparisonPageDto;
import com.leoni.platform.repository.MetalDetailRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class PartMetalComparisonService {

    private final MetalDetailRepository repository;

    public PartMetalComparisonService(MetalDetailRepository repository) {
        this.repository = repository;
    }

    public PartMetalComparisonDto getComparisonByPartNumber(String partNumber) {
        List<Object[]> rows = repository.findComparisonAggByPartNumbers(List.of(partNumber));
        List<PartMetalComparisonDto> result = buildDtos(rows, List.of(partNumber));
        return result.isEmpty() ? new PartMetalComparisonDto() : result.get(0);
    }

    public PartMetalComparisonPageDto getComparisonPage(String search, Pageable pageable) {

        int pageSize = pageable.getPageSize();
        int offset = pageable.getPageNumber() * pageSize;

        List<String> fetchedPartNumbers =
                repository.findDistinctPartNumbersForComparisonFast(
                        search,
                        pageSize + 1,
                        offset
                );

        boolean hasNext = fetchedPartNumbers.size() > pageSize;

        List<String> partNumbers = hasNext
                ? fetchedPartNumbers.subList(0, pageSize)
                : fetchedPartNumbers;

        if (partNumbers.isEmpty()) {
            return new PartMetalComparisonPageDto(
                    new ArrayList<>(),
                    0,
                    pageable.getPageNumber() + 1,
                    pageSize,
                    pageable.getPageNumber()
            );
        }

        List<Object[]> rows = repository.findComparisonAggByPartNumbers(partNumbers);
        List<PartMetalComparisonDto> content = buildDtos(rows, partNumbers);

        int totalPages = hasNext
                ? pageable.getPageNumber() + 2
                : pageable.getPageNumber() + 1;

        return new PartMetalComparisonPageDto(
                content,
                hasNext ? offset + pageSize + 1 : offset + content.size(),
                totalPages,
                pageSize,
                pageable.getPageNumber()
        );
    }
    private List<PartMetalComparisonDto> buildDtos(List<Object[]> rows, List<String> orderedPartNumbers) {
        Map<String, PartMetalComparisonDto> map = new LinkedHashMap<>();

        for (String pn : orderedPartNumbers) {
            PartMetalComparisonDto dto = new PartMetalComparisonDto();
            dto.setPartNumber(pn);
            map.put(normalize(pn), dto);
        }

        for (Object[] row : rows) {
            String partNumber = stringValue(row[0]);
            String leoniPNumber = stringValue(row[1]);
            String metalName = normalizeMetal(stringValue(row[2]));
            String sourceType = stringValue(row[3]);
            Double weight = numberValue(row[4]);

            PartMetalComparisonDto dto = map.get(normalize(partNumber));

            if (dto == null) {
                continue;
            }

            dto.setLeoniPNumber(leoniPNumber);

            boolean technical = "TECHNICAL".equalsIgnoreCase(sourceType);
            boolean commercial = "COMMERCIAL".equalsIgnoreCase(sourceType);

            if (technical) {
                setTechnical(dto, metalName, weight);
            }

            if (commercial) {
                setCommercial(dto, metalName, weight);
            }
        }

        for (PartMetalComparisonDto dto : map.values()) {
            calculateDeltaAndPercentage(dto);
        }

        return map.values()
                .stream()
                .filter(dto -> isValidLeoniPNumber(dto.getLeoniPNumber()))
                .toList();
    }

    private void setTechnical(PartMetalComparisonDto dto, String metal, Double value) {
        switch (metal) {
            case "COPPER" -> dto.setTechnicalCopper(value);
            case "SILVER" -> dto.setTechnicalSilver(value);
            case "GOLD" -> dto.setTechnicalGold(value);
            case "SN" -> dto.setTechnicalSn(value);
            case "ALUMINIUM" -> dto.setTechnicalAluminium(value);
            case "ZINC" -> dto.setTechnicalZinc(value);
        }
    }

    private void setCommercial(PartMetalComparisonDto dto, String metal, Double value) {
        switch (metal) {
            case "COPPER" -> dto.setCommercialCopper(value);
            case "SILVER" -> dto.setCommercialSilver(value);
            case "GOLD" -> dto.setCommercialGold(value);
            case "SN" -> dto.setCommercialSn(value);
            case "ALUMINIUM" -> dto.setCommercialAluminium(value);
            case "ZINC" -> dto.setCommercialZinc(value);
        }
    }

    private void calculateDeltaAndPercentage(PartMetalComparisonDto dto) {
        setDeltaPercentCopper(dto);
        setDeltaPercentSilver(dto);
        setDeltaPercentGold(dto);
        setDeltaPercentSn(dto);
        setDeltaPercentAluminium(dto);
        setDeltaPercentZinc(dto);
    }

    private void setDeltaPercentCopper(PartMetalComparisonDto dto) {
        double tech = value(dto.getTechnicalCopper());
        double comm = value(dto.getCommercialCopper());
        double delta = comm - tech;
        dto.setDeltaCopper(delta);
        dto.setPercentageCopper(tech != 0 ? (delta * 100) / tech : null);
    }

    private void setDeltaPercentSilver(PartMetalComparisonDto dto) {
        double tech = value(dto.getTechnicalSilver());
        double comm = value(dto.getCommercialSilver());
        double delta = comm - tech;
        dto.setDeltaSilver(delta);
        dto.setPercentageSilver(tech != 0 ? (delta * 100) / tech : null);
    }

    private void setDeltaPercentGold(PartMetalComparisonDto dto) {
        double tech = value(dto.getTechnicalGold());
        double comm = value(dto.getCommercialGold());
        double delta = comm - tech;
        dto.setDeltaGold(delta);
        dto.setPercentageGold(tech != 0 ? (delta * 100) / tech : null);
    }

    private void setDeltaPercentSn(PartMetalComparisonDto dto) {
        double tech = value(dto.getTechnicalSn());
        double comm = value(dto.getCommercialSn());
        double delta = comm - tech;
        dto.setDeltaSn(delta);
        dto.setPercentageSn(tech != 0 ? (delta * 100) / tech : null);
    }

    private void setDeltaPercentAluminium(PartMetalComparisonDto dto) {
        double tech = value(dto.getTechnicalAluminium());
        double comm = value(dto.getCommercialAluminium());
        double delta = comm - tech;
        dto.setDeltaAluminium(delta);
        dto.setPercentageAluminium(tech != 0 ? (delta * 100) / tech : null);
    }

    private void setDeltaPercentZinc(PartMetalComparisonDto dto) {
        double tech = value(dto.getTechnicalZinc());
        double comm = value(dto.getCommercialZinc());
        double delta = comm - tech;
        dto.setDeltaZinc(delta);
        dto.setPercentageZinc(tech != 0 ? (delta * 100) / tech : null);
    }

    private double value(Double value) {
        return value != null ? value : 0.0;
    }

    private Double numberValue(Object value) {
        if (value == null) {
            return 0.0;
        }

        return ((Number) value).doubleValue();
    }

    private String stringValue(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase();
    }

    private String normalizeMetal(String value) {
        String metal = normalize(value);

        if ("TIN".equals(metal)) {
            return "SN";
        }

        if ("AL".equals(metal) || "ALUMINUM".equals(metal)) {
            return "ALUMINIUM";
        }

        return metal;
    }

    private boolean isValidLeoniPNumber(String value) {
        return value != null && !value.isBlank() && value.trim().toUpperCase().startsWith("P");
    }
}