package com.leoni.platform.service;

import com.leoni.platform.entity.Supplier;
import com.leoni.platform.repository.SupplierRepository;
import org.springframework.stereotype.Service;

import java.util.List;
@Service
public class SupplierService {

    private final SupplierRepository repo;

    public SupplierService(SupplierRepository repo) {
        this.repo = repo;
    }

    public List<Supplier> findAll() {
        return repo.findAll();
    }

    public Supplier findById(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new RuntimeException("Supplier not found with id: " + id));
    }

    public Supplier create(Supplier supplier) {
        repo.findBySupplierNumberIgnoreCase(supplier.getSupplierNumber()).ifPresent(s -> {
            throw new RuntimeException("Supplier number already exists: " + supplier.getSupplierNumber());
        });

        return repo.save(supplier);
    }

    public Supplier update(Long id, Supplier payload) {
        Supplier existing = findById(id);

        repo.findBySupplierNumberIgnoreCase(payload.getSupplierNumber()).ifPresent(s -> {
            if (!s.getId().equals(id)) {
                throw new RuntimeException("Supplier number already exists: " + payload.getSupplierNumber());
            }
        });

        existing.setSupplierNumber(payload.getSupplierNumber());
        existing.setSupplierName(payload.getSupplierName());
        existing.setMotherCompany(payload.getMotherCompany());
        existing.setRegion(payload.getRegion());

        return repo.save(existing);
    }

    public void delete(Long id) {
        Supplier existing = findById(id);
        repo.delete(existing);
    }

    // 👇 هذه نزيدوها هنا
    public Supplier getOrCreate(String supplierNumber, String supplierName, String motherCompany, String region) {

        return repo.findBySupplierNumberIgnoreCase(supplierNumber)
                .orElseGet(() -> {
                    Supplier supplier = new Supplier();
                    supplier.setSupplierNumber(supplierNumber);
                    supplier.setSupplierName(supplierName);
                    supplier.setMotherCompany(motherCompany);
                    supplier.setRegion(region);
                    return repo.save(supplier);
                });
    }
}