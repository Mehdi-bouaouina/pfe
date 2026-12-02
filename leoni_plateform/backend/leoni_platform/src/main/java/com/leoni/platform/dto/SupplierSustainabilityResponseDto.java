package com.leoni.platform.dto;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SupplierSustainabilityResponseDto {

    private Long id;

    private String supplierName;

    private BigDecimal assessmentScore;

    private BigDecimal complianceScore;

    private BigDecimal transparencyScore;

    private BigDecimal cooperationScore;

    private BigDecimal finalScore;

    private String sustainabilityLevel;

    private String aiPrediction;

    private Double aiConfidence;

    private String aiRecommendation;
    private String assessmentEvaluation;
    private String complianceEvaluation;
    private String transparencyEvaluation;
    private String cooperationEvaluation;
}