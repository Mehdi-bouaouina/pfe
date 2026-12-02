package com.leoni.platform.service;

import com.leoni.platform.entity.SupplierEmail;
import com.leoni.platform.repository.SupplierEmailRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SupplierEmailService {

    private final SupplierEmailRepository supplierEmailRepository;

    public SupplierEmailService(SupplierEmailRepository supplierEmailRepository) {
        this.supplierEmailRepository = supplierEmailRepository;
    }

    public List<String> getEmailsBySupplierName(String supplierName) {
        return supplierEmailRepository.findBySupplierNameIgnoreCase(supplierName)
                .stream()
                .map(SupplierEmail::getEmail)
                .filter(email -> email != null && !email.isBlank())
                .distinct()
                .toList();
    }

    public SupplierEmail addEmail(String supplierName, String email) {
        SupplierEmail supplierEmail = new SupplierEmail();
        supplierEmail.setSupplierName(supplierName);
        supplierEmail.setEmail(email);
        return supplierEmailRepository.save(supplierEmail);
    }
}