package com.leoni.platform.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "suppliers")
@Getter
@Setter
public class Supplier {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "supplierNumber is required")
    @Column(nullable = false, unique = true)
    private String supplierNumber;

    @NotBlank(message = "supplierName is required")
    @Column(nullable = false)
    private String supplierName;

    private String motherCompany;

    private String region;

    public Supplier() {
    }

    public Supplier(Long id, String supplierNumber, String supplierName, String motherCompany, String region) {
        this.id = id;
        this.supplierNumber = supplierNumber;
        this.supplierName = supplierName;
        this.motherCompany = motherCompany;
        this.region = region;
    }
}