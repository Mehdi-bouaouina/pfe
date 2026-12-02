package com.leoni.platform.dto;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CocSupplierRankingResponseDto {

    private Integer rankingPosition;
    private BigDecimal supplierSpendPercent;
    private String supplierName;
    private String alsoKnownAs;
    private String emailContact1;
    private String emailContact2;
    private String acceptanceCocViaNqc;
    private String acceptanceCocViaAriba;
    private String ownCocManualValidation;
    private String rbaCoc;
    private String previousAcceptanceCampaign;
    private String statusText;
    private String automaticStatus;
}