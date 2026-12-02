package com.leoni.platform.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "coc_report_overview")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CocReportOverview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "year_value", nullable = false)
    private Integer year;

    @Column(name = "period_label", nullable = false, length = 100)
    private String periodLabel;

    @Column(name = "as_of_date")
    private LocalDate asOfDate;

    @Column(name = "target_percent", precision = 10, scale = 4)
    private BigDecimal targetPercent;

    @Column(name = "total_suppliers")
    private Integer totalSuppliers;

    @Column(name = "accepted_count")
    private Integer acceptedCount;

    @Column(name = "accepted_suppliers_percent", precision = 10, scale = 4)
    private BigDecimal acceptedSuppliersPercent;

    @Column(name = "accepted_spend_percent", precision = 10, scale = 4)
    private BigDecimal acceptedSpendPercent;

    @Column(name = "own_coc_count")
    private Integer ownCocCount;

    @Column(name = "own_coc_suppliers_percent", precision = 10, scale = 4)
    private BigDecimal ownCocSuppliersPercent;

    @Column(name = "own_coc_spend_percent", precision = 10, scale = 4)
    private BigDecimal ownCocSpendPercent;

    @Column(name = "rejected_count")
    private Integer rejectedCount;

    @Column(name = "rejected_suppliers_percent", precision = 10, scale = 4)
    private BigDecimal rejectedSuppliersPercent;

    @Column(name = "rejected_spend_percent", precision = 10, scale = 4)
    private BigDecimal rejectedSpendPercent;

    @Column(name = "in_progress_count")
    private Integer inProgressCount;

    @Column(name = "in_progress_suppliers_percent", precision = 10, scale = 4)
    private BigDecimal inProgressSuppliersPercent;

    @Column(name = "in_progress_spend_percent", precision = 10, scale = 4)
    private BigDecimal inProgressSpendPercent;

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