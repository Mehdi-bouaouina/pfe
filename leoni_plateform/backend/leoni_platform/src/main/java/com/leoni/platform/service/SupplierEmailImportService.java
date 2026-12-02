package com.leoni.platform.service;

import com.leoni.platform.entity.SupplierEmail;
import com.leoni.platform.repository.SupplierEmailRepository;
import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.*;

@Service
public class SupplierEmailImportService {

    private final SupplierEmailRepository supplierEmailRepository;

    public SupplierEmailImportService(SupplierEmailRepository supplierEmailRepository) {
        this.supplierEmailRepository = supplierEmailRepository;
    }

    public String importSupplierEmails(MultipartFile file) {
        int savedCount = 0;
        int supplierCount = 0;

        try (InputStream inputStream = file.getInputStream();
             Workbook workbook = WorkbookFactory.create(inputStream)) {

            Sheet sheet = workbook.getSheetAt(0);
            Row headerRow = sheet.getRow(0);

            if (headerRow == null) {
                throw new RuntimeException("Excel header row not found.");
            }

            int supplierNameColumn = -1;
            List<Integer> emailColumns = new ArrayList<>();

            for (Cell cell : headerRow) {
                String header = getCellValue(cell).trim().toLowerCase();

                if (header.equals("print supplier name")) {
                    supplierNameColumn = cell.getColumnIndex();
                }

                if (header.startsWith("e-mail")) {
                    emailColumns.add(cell.getColumnIndex());
                }
            }

            if (supplierNameColumn == -1) {
                throw new RuntimeException("Column 'Print supplier name' not found.");
            }

            if (emailColumns.isEmpty()) {
                throw new RuntimeException("No supplier email columns found.");
            }

            supplierEmailRepository.deleteAll();

            Map<String, Set<String>> supplierEmailsMap = new LinkedHashMap<>();

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                String supplierName = getCellValue(row.getCell(supplierNameColumn)).trim();

                if (supplierName.isBlank()) continue;

                String normalizedSupplierName = supplierName.toUpperCase();
                supplierEmailsMap.putIfAbsent(normalizedSupplierName, new LinkedHashSet<>());

                for (Integer emailColumn : emailColumns) {
                    String email = getCellValue(row.getCell(emailColumn)).trim();

                    if (!email.isBlank() && email.contains("@")) {
                        supplierEmailsMap.get(normalizedSupplierName).add(email);
                    }
                }
            }

            for (Map.Entry<String, Set<String>> entry : supplierEmailsMap.entrySet()) {
                supplierCount++;

                for (String email : entry.getValue()) {
                    SupplierEmail supplierEmail = new SupplierEmail();
                    supplierEmail.setSupplierName(entry.getKey());
                    supplierEmail.setEmail(email);

                    supplierEmailRepository.save(supplierEmail);
                    savedCount++;
                }
            }

            return "Supplier emails imported successfully. Suppliers: "
                    + supplierCount + ", Emails: " + savedCount;

        } catch (Exception e) {
            throw new RuntimeException("Failed to import supplier emails: " + e.getMessage(), e);
        }
    }

    private String getCellValue(Cell cell) {
        if (cell == null) return "";

        DataFormatter formatter = new DataFormatter();
        return formatter.formatCellValue(cell);
    }
}