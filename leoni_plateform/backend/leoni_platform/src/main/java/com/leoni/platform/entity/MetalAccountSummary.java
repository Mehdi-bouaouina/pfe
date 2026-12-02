package com.leoni.platform.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(
        name = "metal_account_summary",
        uniqueConstraints = {
                @UniqueConstraint(
                        columnNames = {"metal_name", "account_name", "source_type", "period_month", "period_year"}
                )
        }
)
@Getter
@Setter
public class MetalAccountSummary {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "metal_name", nullable = false)
    private String metalName;

    @Column(name = "account_name", nullable = false)
    private String accountName;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false)
    private SourceType sourceType;

    @Column(name = "total_weight")
    private Double totalWeight;

    @Column(name = "period_month", nullable = false)
    private Integer periodMonth;

    @Column(name = "period_year", nullable = false)
    private Integer periodYear;

    @Column(name = "source_file_name")
    private String sourceFileName;
}