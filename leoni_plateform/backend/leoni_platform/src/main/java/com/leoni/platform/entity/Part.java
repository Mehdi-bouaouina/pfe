package com.leoni.platform.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "parts")
@Getter
@Setter
public class Part {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "system_name")
    private String systemName;

    @Column(name = "part_number", nullable = false)
    private String partNumber;

    @Column(name = "leoni_p_number")
    private String leoniPNumber;

    @Column(name = "part_name")
    private String partName;

    @Column(name = "plant")
    private String plant;

    @Column(name = "region")
    private String region;

    @Column(name = "supplier_pn")
    private String supplierPn;

    @Column(name = "material_group")
    private String materialGroup;

    @Column(name = "quantity")
    private Double quantity;

    @Column(name = "mdm_number")
    private String mdmNumber;

    @Column(name = "average_price")
    private Double averagePrice;

    @Column(name = "purchasing_volume")
    private Double purchasingVolume;

    @Column(name = "ptp")
    private Double ptp;

    @Column(name = "status")
    private String status;

    @Enumerated(EnumType.STRING)
    @Column(name = "file_type", nullable = false)
    private FileType fileType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    private Category category;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id")
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    private Supplier supplier;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "account_id")
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    private Account account;

    @PrePersist
    @PreUpdate
    public void applyDefaults() {
        if (this.fileType == null) {
            this.fileType = FileType.COMMERCIAL;
        }
        if (this.status == null || this.status.isBlank()) {
            this.status = "IMPORTED";
        }
    }
}