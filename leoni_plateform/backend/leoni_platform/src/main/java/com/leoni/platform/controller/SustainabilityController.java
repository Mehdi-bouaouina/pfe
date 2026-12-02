package com.leoni.platform.controller;

import com.leoni.platform.dto.*;

import com.leoni.platform.service.CocReportImportService;
import com.leoni.platform.service.CooperationImportService;
import com.leoni.platform.service.SustainabilityImportService;
import com.leoni.platform.service.SustainabilityReadService;
import com.leoni.platform.service.SustainabilityService;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;


import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/sustainability")
@RequiredArgsConstructor
public class SustainabilityController {

    private final SustainabilityImportService sustainabilityImportService;
    private final SustainabilityService sustainabilityService;
    private final CocReportImportService cocReportImportService;

    private final CooperationImportService cooperationImportService;

    private final SustainabilityReadService sustainabilityReadService;


    private Integer resolveYear(Integer year) {
        return year != null ? year : LocalDate.now().getYear();
    }

    private String resolvePeriodLabel(String periodLabel) {
        if (periodLabel != null && !periodLabel.isBlank()) {
            return periodLabel.trim();
        }

        LocalDate today = LocalDate.now();
        String semester = today.getMonthValue() <= 6 ? "S1" : "S2";

        return semester + "_" + today.getYear();
    }

    @PostMapping("/import")
    public ResponseEntity<SustainabilityImportResultDto> importFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "year", required = false) Integer year,
            @RequestParam(value = "periodLabel", required = false) String periodLabel
    ) {
        Integer finalYear = resolveYear(year);
        String finalPeriodLabel = resolvePeriodLabel(periodLabel);

        SustainabilityImportResultDto result = sustainabilityImportService.importExcel(
                file,
                finalYear,
                finalPeriodLabel,
                "MANUAL"
        );

        return ResponseEntity.ok(result);
    }


    @PostMapping("/import/criteria1")
    public ResponseEntity<SustainabilityImportResultDto> importCriteria1(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "year", required = false) Integer year,
            @RequestParam(value = "periodLabel", required = false) String periodLabel
    ) {
        Integer finalYear = resolveYear(year);
        String finalPeriodLabel = resolvePeriodLabel(periodLabel);

        SustainabilityImportResultDto result =
                sustainabilityImportService.importCriteria1(
                        file,
                        finalYear,
                        finalPeriodLabel,
                        "MANUAL"
                );

        return ResponseEntity.ok(result);
    }


    @PostMapping("/import/criteria2")
    public ResponseEntity<SustainabilityImportResultDto> importCriteria2(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "year", required = false) Integer year,
            @RequestParam(value = "periodLabel", required = false) String periodLabel
    ) {
        Integer finalYear = resolveYear(year);
        String finalPeriodLabel = resolvePeriodLabel(periodLabel);

        return ResponseEntity.ok(
                sustainabilityImportService.importCriteria2(file, finalYear, finalPeriodLabel, "MANUAL")
        );
    }
    @PostMapping("/import/criteria32")
    public ResponseEntity<SustainabilityImportResultDto> importCriteria32(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "year", required = false) Integer year,
            @RequestParam(value = "periodLabel", required = false) String periodLabel
    ) {
        Integer finalYear = resolveYear(year);
        String finalPeriodLabel = resolvePeriodLabel(periodLabel);

        return ResponseEntity.ok(
                sustainabilityImportService.importCriteria32(
                        file,
                        finalYear,
                        finalPeriodLabel,
                        "MANUAL"
                )
        );
    }

    @PostMapping("/import/criteria31")
    public ResponseEntity<SustainabilityImportResultDto> importCriteria31(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "year", required = false) Integer year,
            @RequestParam(value = "periodLabel", required = false) String periodLabel
    ) {
        Integer finalYear = resolveYear(year);
        String finalPeriodLabel = resolvePeriodLabel(periodLabel);

        return ResponseEntity.ok(
                sustainabilityImportService.importCriteria31(
                        file,
                        finalYear,
                        finalPeriodLabel,
                        "MANUAL"
                )
        );
    }

    @PostMapping("/import/criteria4")
    public ResponseEntity<SustainabilityImportResultDto> importCriteria4(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "year", required = false) Integer year,
            @RequestParam(value = "periodLabel", required = false) String periodLabel
    ) {
        Integer finalYear = resolveYear(year);
        String finalPeriodLabel = resolvePeriodLabel(periodLabel);

        return ResponseEntity.ok(
                sustainabilityImportService.importCriteria4(
                        file,
                        finalYear,
                        finalPeriodLabel,
                        "MANUAL"
                )
        );
    }




    @PostMapping("/import/coc-report")
    public ResponseEntity<String> importCocReport(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "year", required = false) Integer year,
            @RequestParam(value = "periodLabel", required = false) String periodLabel
    ) {
        Integer finalYear = resolveYear(year);
        String finalPeriodLabel = resolvePeriodLabel(periodLabel);

        String result = cocReportImportService.importCocReport(file, finalYear, finalPeriodLabel);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/import/cooperation")
    public ResponseEntity<String> importCooperation(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "year", required = false) Integer year,
            @RequestParam(value = "periodLabel", required = false) String periodLabel
    ) {
        Integer finalYear = resolveYear(year);
        String finalPeriodLabel = resolvePeriodLabel(periodLabel);

        String result = cooperationImportService.importCooperation(file, finalYear, finalPeriodLabel);
        return ResponseEntity.ok(result);
    }





    @GetMapping("/all")
    public ResponseEntity<List<SupplierSustainabilityResponseDto>> getAll(
            @RequestParam Integer year,
            @RequestParam String periodLabel
    ) {
        return ResponseEntity.ok(sustainabilityService.getAll(year, periodLabel));
    }

    @GetMapping("/overview")
    public ResponseEntity<SustainabilityOverviewDto> getOverview(
            @RequestParam Integer year,
            @RequestParam String periodLabel
    ) {
        return ResponseEntity.ok(sustainabilityService.getOverview(year, periodLabel));
    }

    @GetMapping("/coc-report/overview")
    public ResponseEntity<CocReportOverviewResponseDto> getCocReportOverview(
            @RequestParam Integer year,
            @RequestParam String periodLabel
    ) {
        return ResponseEntity.ok(
                sustainabilityReadService.getCocReportOverview(year, periodLabel)
        );
    }

    @GetMapping("/coc-report/ranking")
    public ResponseEntity<List<CocSupplierRankingResponseDto>> getCocSupplierRanking(
            @RequestParam Integer year,
            @RequestParam String periodLabel
    ) {
        return ResponseEntity.ok(
                sustainabilityReadService.getCocSupplierRanking(year, periodLabel)
        );
    }




    @GetMapping("/supplier-score-details")
    public ResponseEntity<SupplierScoreDetailsDto> getSupplierScoreDetails(
            @RequestParam Integer year,
            @RequestParam String periodLabel,
            @RequestParam String supplierName
    ) {
        return ResponseEntity.ok(
                sustainabilityService.getSupplierScoreDetails(
                        year,
                        periodLabel,
                        supplierName
                )
        );
    }
}