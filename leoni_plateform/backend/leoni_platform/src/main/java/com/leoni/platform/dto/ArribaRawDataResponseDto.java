package com.leoni.platform.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ArribaRawDataResponseDto {

    private Integer rowNumberExcel;
    private String supplierName;
    private String surveyName;
    private String sectionName;
    private String questionText;
    private String answerText;
    private String statusText;
    private String respondent;
}