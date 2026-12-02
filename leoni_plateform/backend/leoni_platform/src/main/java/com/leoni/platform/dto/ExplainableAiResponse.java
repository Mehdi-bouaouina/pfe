package com.leoni.platform.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class ExplainableAiResponse {

    private Long supplierId;
    private String supplierName;

    private String prediction;
    private Double confidence;

    private List<String> topFactors;
    private List<String> explanation;
}