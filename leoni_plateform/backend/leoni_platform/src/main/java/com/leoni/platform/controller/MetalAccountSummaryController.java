package com.leoni.platform.controller;

import com.leoni.platform.dto.MetalAccountComparisonRowDto;
import com.leoni.platform.entity.SourceType;
import com.leoni.platform.service.MetalAccountSummaryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/metals/account-summary")
@CrossOrigin(origins = "http://localhost:4200")
public class MetalAccountSummaryController {

    private final MetalAccountSummaryService metalAccountSummaryService;

    public MetalAccountSummaryController(MetalAccountSummaryService metalAccountSummaryService) {
        this.metalAccountSummaryService = metalAccountSummaryService;
    }

    @GetMapping("/comparison")
    public ResponseEntity<List<MetalAccountComparisonRowDto>> getComparison(
            @RequestParam String metalName,
            @RequestParam Integer month,
            @RequestParam Integer year
    ) {
        return ResponseEntity.ok(
                metalAccountSummaryService.getComparisonByMetal(metalName, month, year)
        );
    }

    @GetMapping("/totals")
    public ResponseEntity<Map<String, Object>> getTotals(
            @RequestParam String metalName,
            @RequestParam Integer month,
            @RequestParam Integer year
    ) {
        Double technical = metalAccountSummaryService.getTotalByMetalAndSource(
                metalName,
                SourceType.TECHNICAL,
                month,
                year
        );

        Double commercial = metalAccountSummaryService.getTotalByMetalAndSource(
                metalName,
                SourceType.COMMERCIAL,
                month,
                year
        );

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("metalName", metalName);
        response.put("month", month);
        response.put("year", year);
        response.put("technicalTotal", technical);
        response.put("commercialTotal", commercial);
        response.put("difference", technical - commercial);

        return ResponseEntity.ok(response);
    }
}