package com.leoni.platform.dto;

public class MetalAccountWeightDto {

    private String accountName;
    private Double totalWeight;

    public MetalAccountWeightDto() {
    }

    public MetalAccountWeightDto(String accountName, Double totalWeight) {
        this.accountName = accountName;
        this.totalWeight = totalWeight;
    }

    public String getAccountName() {
        return accountName;
    }

    public void setAccountName(String accountName) {
        this.accountName = accountName;
    }

    public Double getTotalWeight() {
        return totalWeight;
    }

    public void setTotalWeight(Double totalWeight) {
        this.totalWeight = totalWeight;
    }
}