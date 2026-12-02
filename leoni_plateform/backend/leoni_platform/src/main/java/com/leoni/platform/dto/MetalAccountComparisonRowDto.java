package com.leoni.platform.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class MetalAccountComparisonRowDto {

    private String accountName;
    private Double technicalWeight;
    private Double commercialWeight;
    private Double difference;
}