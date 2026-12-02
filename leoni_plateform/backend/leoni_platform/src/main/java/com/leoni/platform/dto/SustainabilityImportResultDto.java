package com.leoni.platform.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SustainabilityImportResultDto {

    private String message;
    private String fileName;
    private Integer year;
    private String periodLabel;
    private String importType;
    private int importedSuppliers;
}