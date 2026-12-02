package com.leoni.platform.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "arriba_raw_data")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ArribaRawData {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "year_value", nullable = false)
    private Integer year;

    @Column(name = "period_label", nullable = false, length = 100)
    private String periodLabel;

    @Column(name = "row_number_excel")
    private Integer rowNumberExcel;

    @Column(name = "supplier_name", length = 255)
    private String supplierName;

    @Column(name = "survey_name", length = 255)
    private String surveyName;

    @Column(name = "section_name", length = 255)
    private String sectionName;

    @Column(name = "question_text", columnDefinition = "TEXT")
    private String questionText;

    @Column(name = "answer_text", columnDefinition = "TEXT")
    private String answerText;

    @Column(name = "status_text", length = 255)
    private String statusText;

    @Column(name = "respondent", length = 255)
    private String respondent;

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