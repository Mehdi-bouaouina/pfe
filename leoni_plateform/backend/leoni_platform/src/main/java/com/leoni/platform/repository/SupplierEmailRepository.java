package com.leoni.platform.repository;

import com.leoni.platform.entity.SupplierEmail;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SupplierEmailRepository extends JpaRepository<SupplierEmail, Long> {

    List<SupplierEmail> findBySupplierNameIgnoreCase(String supplierName);

}