package com.leoni.platform.controller;

import com.leoni.platform.service.ComparisonService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/comparison")
@CrossOrigin(origins = "http://localhost:4200")
public class ComparisonController {

    private final ComparisonService comparisonService;

    public ComparisonController(ComparisonService comparisonService) {
        this.comparisonService = comparisonService;
    }

    @GetMapping("/technical")
    public Map<String, Double> getTechnical() {
        return comparisonService.getTechnicalTotalsByMetal();
    }

    @GetMapping("/commercial")
    public Map<String, Double> getCommercial() {
        return comparisonService.getCommercialTotalsByMetal();
    }

    @GetMapping("/totals/technical")
    public Double getTechnicalTotal() {
        return comparisonService.getTechnicalTotalWeight();
    }

    @GetMapping("/totals/commercial")
    public Double getCommercialTotal() {
        return comparisonService.getCommercialTotalWeight();
    }
}