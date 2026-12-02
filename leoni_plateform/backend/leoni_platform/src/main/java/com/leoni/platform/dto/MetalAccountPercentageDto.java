package com.leoni.platform.dto;

public class MetalAccountPercentageDto {

    private String accountName;
    private Double percentage;

    public MetalAccountPercentageDto() {
    }

    public MetalAccountPercentageDto(String accountName, Double percentage) {
        this.accountName = accountName;
        this.percentage = percentage;
    }

    public String getAccountName() {
        return accountName;
    }

    public void setAccountName(String accountName) {
        this.accountName = accountName;
    }

    public Double getPercentage() {
        return percentage;
    }

    public void setPercentage(Double percentage) {
        this.percentage = percentage;
    }
}