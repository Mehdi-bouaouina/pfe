package com.leoni.platform.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CocReportOverviewResponseDto {

    private Integer year;
    private String periodLabel;
    private LocalDate asOfDate;
    private BigDecimal targetPercent;

    private Integer totalSuppliers;

    private Integer acceptedCount;
    private BigDecimal acceptedSuppliersPercent;
    private BigDecimal acceptedSpendPercent;

    private Integer ownCocCount;
    private BigDecimal ownCocSuppliersPercent;
    private BigDecimal ownCocSpendPercent;

    private Integer rejectedCount;
    private BigDecimal rejectedSuppliersPercent;
    private BigDecimal rejectedSpendPercent;

    private Integer inProgressCount;
    private BigDecimal inProgressSuppliersPercent;
    private BigDecimal inProgressSpendPercent;

    private String sourceFileName;
    private String importType;
}