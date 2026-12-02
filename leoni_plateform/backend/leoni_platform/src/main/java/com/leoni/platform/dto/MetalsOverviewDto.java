package com.leoni.platform.dto;

public class MetalsOverviewDto {

    private long totalMetals;
    private long totalAccounts;
    private double totalSapWeight;
    private long totalImportedMetalRows;
    private String topAccount;

    public long getTotalMetals() {
        return totalMetals;
    }

    public void setTotalMetals(long totalMetals) {
        this.totalMetals = totalMetals;
    }

    public long getTotalAccounts() {
        return totalAccounts;
    }

    public void setTotalAccounts(long totalAccounts) {
        this.totalAccounts = totalAccounts;
    }

    public double getTotalSapWeight() {
        return totalSapWeight;
    }

    public void setTotalSapWeight(double totalSapWeight) {
        this.totalSapWeight = totalSapWeight;
    }

    public long getTotalImportedMetalRows() {
        return totalImportedMetalRows;
    }

    public void setTotalImportedMetalRows(long totalImportedMetalRows) {
        this.totalImportedMetalRows = totalImportedMetalRows;
    }

    public String getTopAccount() {
        return topAccount;
    }

    public void setTopAccount(String topAccount) {
        this.topAccount = topAccount;
    }
}