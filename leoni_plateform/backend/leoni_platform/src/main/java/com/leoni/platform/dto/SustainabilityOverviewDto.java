package com.leoni.platform.dto;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SustainabilityOverviewDto {

    private Integer totalSuppliers;
    private BigDecimal averageFinalScore;
    private Integer highCount;
    private Integer mediumCount;
    private Integer lowCount;
}