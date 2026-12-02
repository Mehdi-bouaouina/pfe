package com.leoni.platform.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "supplier_sustainability")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SupplierSustainability {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "supplier_name", nullable = false, length = 255)
    private String supplierName;

    @Column(name = "year_value", nullable = false)
    private Integer year;

    @Column(name = "period_label", nullable = false, length = 100)
    private String periodLabel;

    @Column(name = "assessment_score", precision = 10, scale = 4, nullable = false)
    private BigDecimal assessmentScore;

    @Column(name = "compliance_score", precision = 10, scale = 4, nullable = false)
    private BigDecimal complianceScore;

    @Column(name = "final_score", precision = 10, scale = 4, nullable = false)
    private BigDecimal finalScore;

    @Column(name = "sustainability_level", length = 50)
    private String sustainabilityLevel;

    @Column(name = "source_file_name", length = 255)
    private String sourceFileName;

    @Column(name = "import_type", length = 50)
    private String importType; // MANUAL / AUTOMATIC

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "transparency_score", precision = 10, scale = 4)
    private BigDecimal transparencyScore;

    @Column(name = "cooperation_score", precision = 10, scale = 4)
    private BigDecimal cooperationScore;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "ai_prediction")
    private String aiPrediction;

    @Column(name = "ai_confidence")
    private Double aiConfidence;

    @Column(name = "ai_recommendation", columnDefinition = "TEXT")
    private String aiRecommendation;

    @Column(name = "assessment_evaluation", length = 10)
    private String assessmentEvaluation;

    @Column(name = "compliance_evaluation", length = 10)
    private String complianceEvaluation;

    @Column(name = "transparency_evaluation", length = 10)
    private String transparencyEvaluation;

    @Column(name = "cooperation_evaluation", length = 10)
    private String cooperationEvaluation;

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