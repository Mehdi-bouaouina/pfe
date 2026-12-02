package com.leoni.platform.controller;

import com.leoni.platform.dto.AiPredictionRequest;
import com.leoni.platform.dto.AiPredictionResponse;
import com.leoni.platform.dto.SupplierRiskAnalysisResponse;
import com.leoni.platform.service.AiPredictionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.leoni.platform.dto.ExplainableAiResponse;


@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiPredictionController {

    private final AiPredictionService aiPredictionService;

    @PostMapping("/predict")
    public ResponseEntity<AiPredictionResponse> predict(@RequestBody AiPredictionRequest request) {
        return ResponseEntity.ok(aiPredictionService.predict(request));
    }

    @PostMapping("/predict/supplier/{supplierId}")
    public ResponseEntity<AiPredictionResponse> predictSupplier(@PathVariable Long supplierId) {
        return ResponseEntity.ok(aiPredictionService.predictSupplier(supplierId));
    }

    @GetMapping("/risk-analysis/supplier/{supplierId}")
    public ResponseEntity<SupplierRiskAnalysisResponse> analyzeSupplierRisk(@PathVariable Long supplierId) {
        return ResponseEntity.ok(aiPredictionService.analyzeSupplierRisk(supplierId));
    }

    @GetMapping("/explain/supplier/{supplierId}")
    public ResponseEntity<ExplainableAiResponse> explainSupplierPrediction(
            @PathVariable Long supplierId
    ) {
        return ResponseEntity.ok(
                aiPredictionService.explainSupplierPrediction(supplierId)
        );
    }
}