package com.leoni.platform.service;

import com.leoni.platform.entity.SourceType;
import com.leoni.platform.repository.MetalDetailRepository;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ComparisonService {

    private final MetalDetailRepository metalDetailRepository;

    public ComparisonService(MetalDetailRepository metalDetailRepository) {
        this.metalDetailRepository = metalDetailRepository;
    }

    public Map<String, Double> getTechnicalTotalsByMetal() {
        return buildTotalsByMetal(SourceType.TECHNICAL);
    }

    public Map<String, Double> getCommercialTotalsByMetal() {
        return buildTotalsByMetal(SourceType.COMMERCIAL);
    }

    public Double getTechnicalTotalWeight() {
        Double total = metalDetailRepository.sumWeightBySourceType(SourceType.TECHNICAL);
        return total != null ? total : 0.0;
    }

    public Double getCommercialTotalWeight() {
        Double total = metalDetailRepository.sumWeightBySourceType(SourceType.COMMERCIAL);
        return total != null ? total : 0.0;
    }

    private Map<String, Double> buildTotalsByMetal(SourceType sourceType) {
        List<String> metals = List.of("COPPER", "SN", "GOLD", "SILVER", "ALUMINIUM", "ZINC");

        Map<String, Double> result = new LinkedHashMap<>();

        for (String metal : metals) {
            Double total = metalDetailRepository.sumWeightByMetalAndSourceType(metal, sourceType);
            result.put(metal, total != null ? total : 0.0);
        }

        return result;
    }
}