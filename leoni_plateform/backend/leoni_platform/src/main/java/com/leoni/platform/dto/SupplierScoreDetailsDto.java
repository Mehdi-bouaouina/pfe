package com.leoni.platform.dto;

import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SupplierScoreDetailsDto {

    private String supplierName;

    private BigDecimal assessmentScore;
    private BigDecimal complianceScore;
    private BigDecimal transparencyScore;
    private BigDecimal cooperationScore;
    private BigDecimal finalScore;
    private String assessmentEvaluation;
    private String complianceEvaluation;
    private String transparencyEvaluation;
    private String cooperationEvaluation;

    private String sustainabilityLevel;

    private List<ArribaRawDataResponseDto> transparencyDetails;

    private CocSupplierRankingResponseDto complianceDetails;

    private String cooperationComment;
    private BigDecimal cooperationRating;

    private String finalFormula;

}