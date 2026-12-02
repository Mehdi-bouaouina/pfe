package com.leoni.platform.dto;

import lombok.Data;

@Data
public class AiPredictionRequest {

    private Double assessment_score;
    private Double compliance_score;
    private Double transparency_score;
    private Double cooperation_score;
    private Double final_score;
}