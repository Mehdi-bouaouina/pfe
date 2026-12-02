package com.leoni.platform.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "coc_supplier_ranking")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CocSupplierRanking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "year_value", nullable = false)
    private Integer year;

    @Column(name = "period_label", nullable = false, length = 100)
    private String periodLabel;

    @Column(name = "ranking_position")
    private Integer rankingPosition;

    @Column(name = "supplier_spend_percent", precision = 12, scale = 6)
    private BigDecimal supplierSpendPercent;

    @Column(name = "supplier_name", length = 255)
    private String supplierName;

    @Column(name = "also_known_as", length = 255)
    private String alsoKnownAs;

    @Column(name = "email_contact_1", length = 255)
    private String emailContact1;

    @Column(name = "email_contact_2", length = 255)
    private String emailContact2;

    @Column(name = "acceptance_coc_via_nqc", length = 20)
    private String acceptanceCocViaNqc;

    @Column(name = "acceptance_coc_via_ariba", length = 20)
    private String acceptanceCocViaAriba;

    @Column(name = "own_coc_manual_validation", length = 20)
    private String ownCocManualValidation;

    @Column(name = "rba_coc", length = 20)
    private String rbaCoc;

    @Column(name = "previous_acceptance_campaign", length = 20)
    private String previousAcceptanceCampaign;

    @Column(name = "status_text", length = 255)
    private String statusText;

    @Column(name = "automatic_status", length = 100)
    private String automaticStatus;

    @Column(name = "source_file_name", length = 255)
    private String sourceFileName;

    @Column(name = "import_type", length = 50)
    private String importType;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    public void prePersist() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}