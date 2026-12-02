package com.leoni.platform.service;

import com.leoni.platform.dto.ArribaRawDataResponseDto;
import com.leoni.platform.dto.CocReportOverviewResponseDto;
import com.leoni.platform.dto.CocSupplierRankingResponseDto;
import com.leoni.platform.entity.ArribaRawData;
import com.leoni.platform.entity.CocReportOverview;
import com.leoni.platform.entity.CocSupplierRanking;
import com.leoni.platform.repository.ArribaRawDataRepository;
import com.leoni.platform.repository.CocReportOverviewRepository;
import com.leoni.platform.repository.CocSupplierRankingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SustainabilityReadService {

    private final CocReportOverviewRepository cocReportOverviewRepository;
    private final CocSupplierRankingRepository cocSupplierRankingRepository;
    private final ArribaRawDataRepository arribaRawDataRepository;

    public CocReportOverviewResponseDto getCocReportOverview(Integer year, String periodLabel) {
        CocReportOverview entity = cocReportOverviewRepository
                .findFirstByYearAndPeriodLabelOrderByIdDesc(year, periodLabel)
                .orElseThrow(() -> new RuntimeException("COC report overview not found"));

        return CocReportOverviewResponseDto.builder()
                .year(entity.getYear())
                .periodLabel(entity.getPeriodLabel())
                .asOfDate(entity.getAsOfDate())
                .targetPercent(entity.getTargetPercent())
                .totalSuppliers(entity.getTotalSuppliers())
                .acceptedCount(entity.getAcceptedCount())
                .acceptedSuppliersPercent(entity.getAcceptedSuppliersPercent())
                .acceptedSpendPercent(entity.getAcceptedSpendPercent())
                .ownCocCount(entity.getOwnCocCount())
                .ownCocSuppliersPercent(entity.getOwnCocSuppliersPercent())
                .ownCocSpendPercent(entity.getOwnCocSpendPercent())
                .rejectedCount(entity.getRejectedCount())
                .rejectedSuppliersPercent(entity.getRejectedSuppliersPercent())
                .rejectedSpendPercent(entity.getRejectedSpendPercent())
                .inProgressCount(entity.getInProgressCount())
                .inProgressSuppliersPercent(entity.getInProgressSuppliersPercent())
                .inProgressSpendPercent(entity.getInProgressSpendPercent())
                .sourceFileName(entity.getSourceFileName())
                .importType(entity.getImportType())
                .build();
    }

    public List<CocSupplierRankingResponseDto> getCocSupplierRanking(Integer year, String periodLabel) {
        return cocSupplierRankingRepository
                .findByYearAndPeriodLabelOrderByRankingPositionAsc(year, periodLabel)
                .stream()
                .map(this::mapRankingToDto)
                .toList();
    }

    public List<ArribaRawDataResponseDto> getArribaRawData(Integer year, String periodLabel) {
        return arribaRawDataRepository
                .findByYearAndPeriodLabelOrderByRowNumberExcelAsc(year, periodLabel)
                .stream()
                .map(this::mapArribaToDto)
                .toList();
    }

    public Page<ArribaRawDataResponseDto> getArribaRawDataPage(
            Integer year,
            String periodLabel,
            int page,
            int size
    ) {
        return arribaRawDataRepository
                .findByYearAndPeriodLabelOrderByRowNumberExcelAsc(
                        year,
                        periodLabel,
                        PageRequest.of(page, size)
                )
                .map(this::mapArribaToDto);
    }

    private CocSupplierRankingResponseDto mapRankingToDto(CocSupplierRanking entity) {
        return CocSupplierRankingResponseDto.builder()
                .rankingPosition(entity.getRankingPosition())
                .supplierSpendPercent(entity.getSupplierSpendPercent())
                .supplierName(entity.getSupplierName())
                .alsoKnownAs(entity.getAlsoKnownAs())
                .emailContact1(entity.getEmailContact1())
                .emailContact2(entity.getEmailContact2())
                .acceptanceCocViaNqc(entity.getAcceptanceCocViaNqc())
                .acceptanceCocViaAriba(entity.getAcceptanceCocViaAriba())
                .ownCocManualValidation(entity.getOwnCocManualValidation())
                .rbaCoc(entity.getRbaCoc())
                .previousAcceptanceCampaign(entity.getPreviousAcceptanceCampaign())
                .statusText(entity.getStatusText())
                .automaticStatus(entity.getAutomaticStatus())
                .build();
    }

    private ArribaRawDataResponseDto mapArribaToDto(ArribaRawData entity) {
        return ArribaRawDataResponseDto.builder()
                .rowNumberExcel(entity.getRowNumberExcel())
                .supplierName(entity.getSupplierName())
                .surveyName(entity.getSurveyName())
                .sectionName(entity.getSectionName())
                .questionText(entity.getQuestionText())
                .answerText(entity.getAnswerText())
                .statusText(entity.getStatusText())
                .respondent(entity.getRespondent())
                .build();
    }
}