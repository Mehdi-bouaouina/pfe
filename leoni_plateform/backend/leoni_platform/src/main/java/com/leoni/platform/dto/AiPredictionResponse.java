package com.leoni.platform.dto;

import lombok.Data;

import java.util.Map;

@Data
public class AiPredictionResponse {

    private String prediction;
    private Double confidence;
    private Map<String, Double> probabilities;
    private String recommendation;
}