package com.leoni.platform.controller;

import com.leoni.platform.entity.SupplierEmail;
import com.leoni.platform.service.SupplierEmailImportService;
import com.leoni.platform.service.SupplierEmailService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/supplier-emails")
@CrossOrigin(origins = "http://localhost:4200")
public class SupplierEmailController {

    private final SupplierEmailService supplierEmailService;
    private final SupplierEmailImportService supplierEmailImportService;

    public SupplierEmailController(
            SupplierEmailService supplierEmailService,
            SupplierEmailImportService supplierEmailImportService
    ) {
        this.supplierEmailService = supplierEmailService;
        this.supplierEmailImportService = supplierEmailImportService;
    }

    @GetMapping("/{supplierName}")
    public List<String> getEmailsBySupplierName(@PathVariable String supplierName) {
        return supplierEmailService.getEmailsBySupplierName(supplierName);
    }

    @PostMapping
    public SupplierEmail addEmail(
            @RequestParam String supplierName,
            @RequestParam String email
    ) {
        return supplierEmailService.addEmail(supplierName, email);
    }

    @PostMapping("/import")
    public String importSupplierEmails(@RequestParam("file") MultipartFile file) {
        return supplierEmailImportService.importSupplierEmails(file);
    }
}