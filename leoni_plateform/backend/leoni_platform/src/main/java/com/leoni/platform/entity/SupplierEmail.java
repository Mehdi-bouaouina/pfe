package com.leoni.platform.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "supplier_email")
public class SupplierEmail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "supplier_name", nullable = false)
    private String supplierName;

    @Column(name = "email", nullable = false)
    private String email;

    public SupplierEmail() {
    }

    public SupplierEmail(Long id, String supplierName, String email) {
        this.id = id;
        this.supplierName = supplierName;
        this.email = email;
    }

    public Long getId() {
        return id;
    }

    public String getSupplierName() {
        return supplierName;
    }

    public String getEmail() {
        return email;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setSupplierName(String supplierName) {
        this.supplierName = supplierName;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}