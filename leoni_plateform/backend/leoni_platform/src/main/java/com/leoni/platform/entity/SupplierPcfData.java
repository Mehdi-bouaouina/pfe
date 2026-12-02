package com.leoni.platform.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "supplier_pcf_data")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SupplierPcfData {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "supplier_name", length = 255)
    private String supplierName;

    @Column(name = "year_value")
    private Integer year;

    @Column(name = "period_label", length = 100)
    private String periodLabel;

    @Column(name = "pcf_status", length = 255)
    private String pcfStatus;

    @Column(name = "pcf_score", precision = 10, scale = 4)
    private BigDecimal pcfScore;

    @Column(name = "source_file_name", length = 255)
    private String sourceFileName;

    @Column(name = "import_type", length = 50)
    private String importType;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        this.createdAt = LocalDateTime.now();
    }
}