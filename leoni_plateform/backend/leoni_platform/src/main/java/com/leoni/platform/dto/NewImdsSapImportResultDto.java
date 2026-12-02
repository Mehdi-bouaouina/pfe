package com.leoni.platform.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NewImdsSapImportResultDto {

    private String message;
    private String fileName;
    private String sourceType;
    private int importedRows;
}