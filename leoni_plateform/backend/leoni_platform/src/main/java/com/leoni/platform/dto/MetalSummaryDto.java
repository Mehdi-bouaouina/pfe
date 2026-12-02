package com.leoni.platform.dto;

public class MetalSummaryDto {

    private String metalName;
    private Double totalWeight;
    private Long occurrences;

    public MetalSummaryDto() {
    }

    public MetalSummaryDto(String metalName, Double totalWeight, Long occurrences) {
        this.metalName = metalName;
        this.totalWeight = totalWeight;
        this.occurrences = occurrences;
    }

    public String getMetalName() {
        return metalName;
    }

    public void setMetalName(String metalName) {
        this.metalName = metalName;
    }

    public Double getTotalWeight() {
        return totalWeight;
    }

    public void setTotalWeight(Double totalWeight) {
        this.totalWeight = totalWeight;
    }

    public Long getOccurrences() {
        return occurrences;
    }

    public void setOccurrences(Long occurrences) {
        this.occurrences = occurrences;
    }
}