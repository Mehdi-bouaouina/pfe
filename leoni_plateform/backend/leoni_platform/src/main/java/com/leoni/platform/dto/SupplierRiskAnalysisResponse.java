package com.leoni.platform.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@Builder
public class SupplierRiskAnalysisResponse {

    private Long supplierId;
    private String supplierName;

    private String prediction;
    private Double confidence;
    private Map<String, Double> probabilities;
    private String recommendation;

    private String riskLevel;
    private List<String> reasons;
    private List<String> improvementPlan;
}