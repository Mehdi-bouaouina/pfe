package com.leoni.platform.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "supplier_cooperation_data")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SupplierCooperationData {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "supplier_name", length = 255)
    private String supplierName;

    @Column(name = "year_value")
    private Integer year;

    @Column(name = "period_label", length = 100)
    private String periodLabel;

    private BigDecimal ghgReductionTargets;
    private BigDecimal renewableEnergy;
    private BigDecimal sbtiVerification;
    private BigDecimal cdpScoring;
    private BigDecimal csrRequirement;
    private BigDecimal proactivenessCooperation;
    private BigDecimal rating;

    @Column(length = 1000)
    private String comment;

    private String sourceFileName;
    private String importType;

    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        this.createdAt = LocalDateTime.now();
    }
}