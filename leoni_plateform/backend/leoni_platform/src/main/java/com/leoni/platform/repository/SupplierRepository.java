package com.leoni.platform.repository;

import com.leoni.platform.entity.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {
    Optional<Supplier> findBySupplierNumberIgnoreCase(String supplierNumber);
}