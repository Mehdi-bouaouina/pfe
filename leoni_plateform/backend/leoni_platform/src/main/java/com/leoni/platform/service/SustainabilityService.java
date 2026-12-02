package com.leoni.platform.service;

import com.leoni.platform.dto.SupplierSustainabilityResponseDto;
import com.leoni.platform.dto.SustainabilityOverviewDto;
import com.leoni.platform.entity.SupplierSustainability;
import com.leoni.platform.repository.SupplierSustainabilityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import com.leoni.platform.dto.SupplierScoreDetailsDto;
import com.leoni.platform.dto.ArribaRawDataResponseDto;
import com.leoni.platform.dto.CocSupplierRankingResponseDto;
import com.leoni.platform.entity.ArribaRawData;
import com.leoni.platform.entity.CocSupplierRanking;
import com.leoni.platform.entity.SupplierCooperationData;
import com.leoni.platform.repository.ArribaRawDataRepository;
import com.leoni.platform.repository.CocSupplierRankingRepository;
import com.leoni.platform.repository.SupplierCooperationDataRepository;
@Service
@RequiredArgsConstructor
public class SustainabilityService {

    private final SupplierSustainabilityRepository repository;
    private final ArribaRawDataRepository arribaRepository;
    private final CocSupplierRankingRepository cocRepository;
    private final SupplierCooperationDataRepository cooperationRepository;

    public List<SupplierSustainabilityResponseDto> getAll(Integer year, String periodLabel) {
        return repository.findByYearAndPeriodLabelOrderBySupplierNameAsc(year, periodLabel)
                .stream()
                .map(this::mapToDto)
                .toList();
    }

    public SustainabilityOverviewDto getOverview(Integer year, String periodLabel) {
        List<SupplierSustainability> suppliers =
                repository.findByYearAndPeriodLabelOrderBySupplierNameAsc(year, periodLabel);

        int totalSuppliers = suppliers.size();

        BigDecimal totalScore = suppliers.stream()
                .map(SupplierSustainability::getFinalScore)
                .filter(score -> score != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal averageFinalScore = BigDecimal.ZERO;

        if (totalSuppliers > 0) {
            averageFinalScore = totalScore.divide(
                    BigDecimal.valueOf(totalSuppliers),
                    2,
                    RoundingMode.HALF_UP
            );
        }

        long highCount = suppliers.stream()
                .filter(s -> "HIGH".equalsIgnoreCase(s.getSustainabilityLevel()))
                .count();

        long mediumCount = suppliers.stream()
                .filter(s -> "MEDIUM".equalsIgnoreCase(s.getSustainabilityLevel()))
                .count();

        long lowCount = suppliers.stream()
                .filter(s -> "LOW".equalsIgnoreCase(s.getSustainabilityLevel()))
                .count();

        return SustainabilityOverviewDto.builder()
                .totalSuppliers(totalSuppliers)
                .averageFinalScore(averageFinalScore)
                .highCount((int) highCount)
                .mediumCount((int) mediumCount)
                .lowCount((int) lowCount)
                .build();
    }

    public BigDecimal calculateFinalScore(
            BigDecimal assessmentScore,
            BigDecimal complianceScore,
            BigDecimal transparencyScore,
            BigDecimal cooperationScore
    ) {
        if (assessmentScore == null) assessmentScore = BigDecimal.ZERO;
        if (complianceScore == null) complianceScore = BigDecimal.ZERO;
        if (transparencyScore == null) transparencyScore = BigDecimal.ZERO;
        if (cooperationScore == null) cooperationScore = BigDecimal.ZERO;

        return assessmentScore.multiply(BigDecimal.valueOf(0.50))
                .add(complianceScore.multiply(BigDecimal.valueOf(0.20)))
                .add(transparencyScore.multiply(BigDecimal.valueOf(0.20)))
                .add(cooperationScore.multiply(BigDecimal.valueOf(0.10)))
                .setScale(2, RoundingMode.HALF_UP);
    }

    public String getLevel(BigDecimal finalScore) {
        if (finalScore == null) return "LOW";

        if (finalScore.compareTo(BigDecimal.valueOf(30)) < 0) {
            return "LOW";
        }

        if (finalScore.compareTo(BigDecimal.valueOf(80)) < 0) {
            return "MEDIUM";
        }

        return "HIGH";
    }
    public SupplierScoreDetailsDto getSupplierScoreDetails(
            Integer year,
            String periodLabel,
            String supplierName
    ) {

        SupplierSustainability supplier =
                repository.findFirstByYearAndPeriodLabelAndSupplierNameIgnoreCase(
                                year,
                                periodLabel,
                                supplierName
                        )
                        .orElseThrow(() -> new RuntimeException("Supplier not found"));

        List<ArribaRawData> transparencyRows =
                arribaRepository.findByYearAndPeriodLabelAndSupplierNameIgnoreCase(
                        year,
                        periodLabel,
                        supplierName
                );

        CocSupplierRanking coc =
                cocRepository.findFirstByYearAndPeriodLabelAndSupplierNameIgnoreCase(
                        year,
                        periodLabel,
                        supplierName
                ).orElse(null);

        SupplierCooperationData cooperation =
                cooperationRepository
                        .findByYearAndPeriodLabelAndSupplierNameIgnoreCase(
                                year,
                                periodLabel,
                                supplierName
                        )
                        .stream()
                        .findFirst()
                        .orElse(null);

        return SupplierScoreDetailsDto.builder()
                .supplierName(supplierName)

                .assessmentScore(supplier.getAssessmentScore())
                .complianceScore(supplier.getComplianceScore())
                .transparencyScore(supplier.getTransparencyScore())
                .cooperationScore(supplier.getCooperationScore())
                .finalScore(supplier.getFinalScore())
                .sustainabilityLevel(supplier.getSustainabilityLevel())
                .assessmentEvaluation(supplier.getAssessmentEvaluation())
                .complianceEvaluation(supplier.getComplianceEvaluation())
                .transparencyEvaluation(supplier.getTransparencyEvaluation())
                .cooperationEvaluation(supplier.getCooperationEvaluation())

                .transparencyDetails(
                        transparencyRows.stream()
                                .map(row -> ArribaRawDataResponseDto.builder()
                                        .rowNumberExcel(row.getRowNumberExcel())
                                        .supplierName(row.getSupplierName())
                                        .surveyName(row.getSurveyName())
                                        .sectionName(row.getSectionName())
                                        .questionText(row.getQuestionText())
                                        .answerText(row.getAnswerText())
                                        .statusText(row.getStatusText())
                                        .respondent(row.getRespondent())
                                        .build())
                                .toList()
                )

                .complianceDetails(
                        coc == null ? null :
                                CocSupplierRankingResponseDto.builder()
                                        .rankingPosition(coc.getRankingPosition())
                                        .supplierName(coc.getSupplierName())
                                        .statusText(coc.getStatusText())
                                        .acceptanceCocViaNqc(coc.getAcceptanceCocViaNqc())
                                        .acceptanceCocViaAriba(coc.getAcceptanceCocViaAriba())
                                        .build()
                )

                .cooperationComment(
                        cooperation != null ? cooperation.getComment() : null
                )

                .cooperationRating(
                        cooperation != null ? cooperation.getRating() : null
                )

                .finalFormula(
                        "(" + supplier.getAssessmentScore() + " × 50%) + "
                                + "(" + supplier.getComplianceScore() + " × 20%) + "
                                + "(" + supplier.getTransparencyScore() + " × 20%) + "
                                + "(" + supplier.getCooperationScore() + " × 10%)"
                )

                .build();
    }

    public String getRecommendation(BigDecimal finalScore) {
        if (finalScore == null) return "Risky supplier for sustainability";

        if (finalScore.compareTo(BigDecimal.valueOf(30)) < 0) {
            return "Risky supplier for sustainability";
        }

        if (finalScore.compareTo(BigDecimal.valueOf(80)) < 0) {
            return "Needs sustainability improvement";
        }

        return "Recommended sustainable supplier";
    }

    private SupplierSustainabilityResponseDto mapToDto(SupplierSustainability entity) {
        return SupplierSustainabilityResponseDto.builder()
                .id(entity.getId())
                .supplierName(entity.getSupplierName())
                .assessmentScore(entity.getAssessmentScore())
                .complianceScore(entity.getComplianceScore())
                .transparencyScore(entity.getTransparencyScore())
                .cooperationScore(entity.getCooperationScore())
                .finalScore(entity.getFinalScore())
                .sustainabilityLevel(entity.getSustainabilityLevel())
                .aiPrediction(entity.getAiPrediction())
                .aiConfidence(entity.getAiConfidence())
                .aiRecommendation(entity.getAiRecommendation())
                .assessmentEvaluation(entity.getAssessmentEvaluation())
                .complianceEvaluation(entity.getComplianceEvaluation())
                .transparencyEvaluation(entity.getTransparencyEvaluation())
                .cooperationEvaluation(entity.getCooperationEvaluation())
                .build();
    }
}