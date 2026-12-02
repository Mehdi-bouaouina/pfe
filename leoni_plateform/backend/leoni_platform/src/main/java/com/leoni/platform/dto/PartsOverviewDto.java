package com.leoni.platform.dto;

public class PartsOverviewDto {
    private Long totalParts;
    private Long totalSuppliers;
    private Long totalRegions;
    private Long importedParts;

    public PartsOverviewDto(Long totalParts, Long importedParts, Long totalSuppliers, Long totalRegions) {
        this.totalParts = totalParts;
        this.importedParts = importedParts;
        this.totalSuppliers = totalSuppliers;
        this.totalRegions = totalRegions;
    }

    public Long getImportedParts() {
        return importedParts;
    }

    public Long getTotalParts() { return totalParts; }
    public Long getTotalSuppliers() { return totalSuppliers; }
    public Long getTotalRegions() { return totalRegions; }
}