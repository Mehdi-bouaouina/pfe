package com.leoni.platform.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NewImdsSapDataResponseDto {

    private Long id;
    private String partNumber;
    private String metalName;
    private Double weight;
    private String sourceType;
    private String sourceFileName;
}