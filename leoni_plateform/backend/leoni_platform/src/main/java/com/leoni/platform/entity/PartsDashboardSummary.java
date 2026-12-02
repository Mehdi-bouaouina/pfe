package com.leoni.platform.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "parts_dashboard_summary")
@Getter
@Setter
public class PartsDashboardSummary {

    @Id
    private Long id;

    private Long totalParts;
    private Long totalSuppliers;
    private Long totalRegions;
    private Long importedParts;
}