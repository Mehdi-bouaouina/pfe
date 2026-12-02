package com.leoni.platform.service;

import com.leoni.platform.dto.AiPredictionRequest;
import com.leoni.platform.dto.AiPredictionResponse;
import com.leoni.platform.dto.ExplainableAiResponse;
import com.leoni.platform.dto.SupplierRiskAnalysisResponse;
import com.leoni.platform.entity.SupplierSustainability;
import com.leoni.platform.repository.SupplierSustainabilityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AiPredictionService {

    @Value("${ai.url}")
    private String aiUrl;

    private final SupplierSustainabilityRepository sustainabilityRepository;
    private final RestTemplate restTemplate = new RestTemplate();

    public AiPredictionResponse predict(AiPredictionRequest request) {
        return restTemplate.postForObject(aiUrl, request, AiPredictionResponse.class);
    }

    public AiPredictionResponse predictSupplier(Long supplierId) {
        SupplierSustainability supplier = getSupplier(supplierId);
        AiPredictionResponse response = predict(buildRequest(supplier));

        supplier.setAiPrediction(response.getPrediction());
        supplier.setAiConfidence(response.getConfidence());
        supplier.setAiRecommendation(response.getRecommendation());
        sustainabilityRepository.save(supplier);

        return response;
    }

    public SupplierRiskAnalysisResponse analyzeSupplierRisk(Long supplierId) {
        SupplierSustainability supplier = getSupplier(supplierId);
        AiPredictionResponse ai = predictSupplier(supplierId);

        List<String> reasons = new ArrayList<>();
        List<String> improvementPlan = new ArrayList<>();

        double assessment = toDouble(supplier.getAssessmentScore());
        double compliance = toDouble(supplier.getComplianceScore());
        double transparency = toDouble(supplier.getTransparencyScore());
        double cooperation = toDouble(supplier.getCooperationScore());
        double finalScore = toDouble(supplier.getFinalScore());

        if (assessment < 60) {
            reasons.add("Low sustainability assessment performance.");
            improvementPlan.add("Improve supplier assessment results through corrective sustainability actions.");
        }

        if (compliance < 60) {
            reasons.add("Weak Code of Conduct compliance.");
            improvementPlan.add("Request supplier to accept and comply with LEONI Code of Conduct.");
        }

        if (transparency < 60) {
            reasons.add("Low data transparency and quality score.");
            improvementPlan.add("Improve IMDS, CMRT/EMRT and PCF reporting completeness.");
        }

        if (cooperation < 60) {
            reasons.add("Weak cooperation and support from the supplier.");
            improvementPlan.add("Schedule follow-up meetings and request a clear sustainability action plan.");
        }

        if (finalScore < 30) {
            reasons.add("Very low global sustainability score.");
            improvementPlan.add("Escalate supplier for urgent sustainability review.");
        } else if (finalScore < 80) {
            reasons.add("Supplier still needs sustainability improvement.");
            improvementPlan.add("Monitor progress and define improvement targets for the next evaluation period.");
        }

        String riskLevel = calculateRiskLevel(finalScore, transparency, cooperation, compliance);

        if (reasons.isEmpty()) {
            reasons.add("Supplier shows strong sustainability performance across key criteria.");
        }

        if (improvementPlan.isEmpty()) {
            improvementPlan.add("Maintain current sustainability performance and continue periodic monitoring.");
        }

        return SupplierRiskAnalysisResponse.builder()
                .supplierId(supplier.getId())
                .supplierName(supplier.getSupplierName())
                .prediction(ai.getPrediction())
                .confidence(ai.getConfidence())
                .probabilities(ai.getProbabilities())
                .recommendation(ai.getRecommendation())
                .riskLevel(riskLevel)
                .reasons(reasons)
                .improvementPlan(improvementPlan)
                .build();
    }

    public ExplainableAiResponse explainSupplierPrediction(Long supplierId) {
        SupplierSustainability supplier = getSupplier(supplierId);
        AiPredictionResponse ai = predictSupplier(supplierId);

        List<String> topFactors = new ArrayList<>();
        List<String> explanation = new ArrayList<>();

        double assessment = toDouble(supplier.getAssessmentScore());
        double compliance = toDouble(supplier.getComplianceScore());
        double transparency = toDouble(supplier.getTransparencyScore());
        double cooperation = toDouble(supplier.getCooperationScore());
        double finalScore = toDouble(supplier.getFinalScore());

        if (assessment < 60) {
            topFactors.add("Assessment Score");
            explanation.add("The assessment score is low and negatively impacts the sustainability prediction.");
        } else {
            explanation.add("The assessment score contributes positively to the prediction.");
        }

        if (compliance < 60) {
            topFactors.add("Compliance Score");
            explanation.add("Weak Code of Conduct compliance increases supplier sustainability risk.");
        } else {
            explanation.add("Compliance score supports a stronger sustainability classification.");
        }

        if (transparency < 60) {
            topFactors.add("Transparency Score");
            explanation.add("Low transparency indicates missing or incomplete IMDS, CMRT/EMRT or PCF data.");
        } else {
            explanation.add("Transparency score contributes positively because sustainability data is available and reliable.");
        }

        if (cooperation < 60) {
            topFactors.add("Cooperation Score");
            explanation.add("Weak cooperation reduces confidence in supplier sustainability progress.");
        } else {
            explanation.add("Cooperation score shows supplier engagement and supports the prediction.");
        }

        if (finalScore < 80) {
            topFactors.add("Final Score");
            explanation.add("The final score keeps the supplier below the HIGH sustainability level.");
        } else {
            explanation.add("The final score is strong and supports a HIGH sustainability prediction.");
        }

        if (topFactors.isEmpty()) {
            topFactors.add("Final Score");
            topFactors.add("Transparency Score");
            topFactors.add("Assessment Score");
        }

        return ExplainableAiResponse.builder()
                .supplierId(supplier.getId())
                .supplierName(supplier.getSupplierName())
                .prediction(ai.getPrediction())
                .confidence(ai.getConfidence())
                .topFactors(topFactors)
                .explanation(explanation)
                .build();
    }

    private SupplierSustainability getSupplier(Long supplierId) {
        return sustainabilityRepository.findById(supplierId)
                .orElseThrow(() -> new RuntimeException("Supplier sustainability record not found"));
    }

    private AiPredictionRequest buildRequest(SupplierSustainability supplier) {
        AiPredictionRequest request = new AiPredictionRequest();
        request.setAssessment_score(toDouble(supplier.getAssessmentScore()));
        request.setCompliance_score(toDouble(supplier.getComplianceScore()));
        request.setTransparency_score(toDouble(supplier.getTransparencyScore()));
        request.setCooperation_score(toDouble(supplier.getCooperationScore()));
        request.setFinal_score(toDouble(supplier.getFinalScore()));
        return request;
    }

    private String calculateRiskLevel(double finalScore, double transparency, double cooperation, double compliance) {
        if (finalScore < 30 || transparency < 30 || cooperation < 30 || compliance < 30) {
            return "HIGH";
        }

        if (finalScore < 80 || transparency < 60 || cooperation < 60 || compliance < 60) {
            return "MEDIUM";
        }

        return "LOW";
    }

    private Double toDouble(BigDecimal value) {
        return value == null ? 0.0 : value.doubleValue();
    }
}