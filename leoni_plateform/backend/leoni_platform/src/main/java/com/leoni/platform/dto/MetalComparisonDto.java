package com.leoni.platform.dto;

public class MetalComparisonDto {
    private String metalName;
    private Double commercialWeight;
    private Double technicalWeight;
    private Double difference;

    public MetalComparisonDto() {
    }

    public MetalComparisonDto(String metalName, Double commercialWeight, Double technicalWeight, Double difference) {
        this.metalName = metalName;
        this.commercialWeight = commercialWeight;
        this.technicalWeight = technicalWeight;
        this.difference = difference;
    }

    public String getMetalName() {
        return metalName;
    }

    public void setMetalName(String metalName) {
        this.metalName = metalName;
    }

    public Double getCommercialWeight() {
        return commercialWeight;
    }

    public void setCommercialWeight(Double commercialWeight) {
        this.commercialWeight = commercialWeight;
    }

    public Double getTechnicalWeight() {
        return technicalWeight;
    }

    public void setTechnicalWeight(Double technicalWeight) {
        this.technicalWeight = technicalWeight;
    }

    public Double getDifference() {
        return difference;
    }

    public void setDifference(Double difference) {
        this.difference = difference;
    }
}