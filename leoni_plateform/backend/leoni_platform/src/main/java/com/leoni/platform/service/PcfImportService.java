package com.leoni.platform.service;

import com.leoni.platform.entity.SupplierPcfData;
import com.leoni.platform.entity.SupplierSustainability;
import com.leoni.platform.repository.SupplierPcfDataRepository;
import com.leoni.platform.repository.SupplierSustainabilityRepository;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PcfImportService {

    private final SupplierPcfDataRepository pcfRepository;
    private final SupplierSustainabilityRepository sustainabilityRepository;

    public String importPcf(MultipartFile file, Integer year, String periodLabel) {
        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {

            Sheet sheet = workbook.getSheet("Feuil1");
            if (sheet == null) {
                sheet = workbook.getSheet("all");
            }
            if (sheet == null) {
                throw new RuntimeException("No valid PCF sheet found. Expected 'Feuil1' or 'all'.");
            }

            pcfRepository.deleteByYearAndPeriodLabel(year, periodLabel);

            int imported = 0;
            int updated = 0;

            int startRow = sheet.getSheetName().equalsIgnoreCase("Feuil1") ? 0 : 2;

            for (int i = startRow; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                String supplierName = getString(row.getCell(0));
                if (supplierName.isBlank()) continue;

                String status = getString(row.getCell(1));
                if (sheet.getSheetName().equalsIgnoreCase("all")) {
                    status = getString(row.getCell(3));
                }

                BigDecimal pcfScore = mapPcfStatusToScore(status);

                SupplierPcfData data = SupplierPcfData.builder()
                        .supplierName(supplierName)
                        .year(year)
                        .periodLabel(periodLabel)
                        .pcfStatus(status)
                        .pcfScore(pcfScore)
                        .sourceFileName(file.getOriginalFilename())
                        .importType("MANUAL")
                        .build();

                pcfRepository.save(data);
                imported++;

                SupplierSustainability supplier = findBestMatch(year, periodLabel, supplierName);

                if (supplier != null) {
                    BigDecimal newTransparencyScore = calculateTransparencyWithPcf(
                            supplier.getTransparencyScore(),
                            pcfScore
                    );

                    supplier.setTransparencyScore(newTransparencyScore);
                    recalculateFinalScore(supplier);
                    sustainabilityRepository.save(supplier);
                    updated++;
                }
            }

            return "PCF file imported successfully - rows: " + imported + ", sustainability updated: " + updated;

        } catch (Exception e) {
            throw new RuntimeException("Error importing PCF file: " + e.getMessage(), e);
        }
    }

    private BigDecimal calculateTransparencyWithPcf(BigDecimal currentTransparency, BigDecimal pcfScore) {
        BigDecimal imdsCmrtPart = currentTransparency == null ? BigDecimal.ZERO : currentTransparency;

        BigDecimal pcfPart = pcfScore == null ? BigDecimal.ZERO : pcfScore.multiply(BigDecimal.valueOf(0.20));

        return imdsCmrtPart.add(pcfPart).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal mapPcfStatusToScore(String status) {
        if (status == null) return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        String s = status.trim().toLowerCase();

        if (s.contains("received") || s.contains("available")) {
            return BigDecimal.valueOf(100).setScale(2, RoundingMode.HALF_UP);
        }

        if (s.contains("calculation in progress")
                || s.contains("roadmap received")
                || s.equals("in progress")) {
            return BigDecimal.valueOf(80).setScale(2, RoundingMode.HALF_UP);
        }

        if (s.contains("working on roadmap")
                || s.contains("request for support")) {
            return BigDecimal.valueOf(60).setScale(2, RoundingMode.HALF_UP);
        }

        if (s.contains("not available")
                || s.contains("rejected")
                || s.contains("no answer")
                || s.contains("no feedback")
                || s.contains("send no")) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    private void recalculateFinalScore(SupplierSustainability entity) {
        BigDecimal assessment = value(entity.getAssessmentScore());
        BigDecimal compliance = value(entity.getComplianceScore());
        BigDecimal transparency = value(entity.getTransparencyScore());
        BigDecimal cooperation = value(entity.getCooperationScore());

        BigDecimal finalScore = assessment.multiply(BigDecimal.valueOf(0.50))
                .add(compliance.multiply(BigDecimal.valueOf(0.20)))
                .add(transparency.multiply(BigDecimal.valueOf(0.20)))
                .add(cooperation.multiply(BigDecimal.valueOf(0.10)))
                .setScale(2, RoundingMode.HALF_UP);

        entity.setFinalScore(finalScore);

        if (finalScore.compareTo(BigDecimal.valueOf(30)) < 0) {
            entity.setSustainabilityLevel("LOW");
            entity.setAiRecommendation("Risky supplier for sustainability");
        } else if (finalScore.compareTo(BigDecimal.valueOf(80)) < 0) {
            entity.setSustainabilityLevel("MEDIUM");
            entity.setAiRecommendation("Needs sustainability improvement");
        } else {
            entity.setSustainabilityLevel("HIGH");
            entity.setAiRecommendation("Recommended sustainable supplier");
        }
    }

    private SupplierSustainability findBestMatch(Integer year, String periodLabel, String supplierName) {
        String normalized = normalize(supplierName);

        List<SupplierSustainability> suppliers =
                sustainabilityRepository.findByYearAndPeriodLabelOrderBySupplierNameAsc(year, periodLabel);

        for (SupplierSustainability supplier : suppliers) {
            String dbName = normalize(supplier.getSupplierName());

            if (dbName.equals(normalized)
                    || dbName.contains(normalized)
                    || normalized.contains(dbName)) {
                return supplier;
            }
        }

        return null;
    }

    private BigDecimal value(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private String getString(Cell cell) {
        if (cell == null) return "";

        try {
            if (cell.getCellType() == CellType.STRING) {
                return cell.getStringCellValue().trim();
            }

            if (cell.getCellType() == CellType.NUMERIC) {
                return BigDecimal.valueOf(cell.getNumericCellValue())
                        .stripTrailingZeros()
                        .toPlainString();
            }

            if (cell.getCellType() == CellType.FORMULA) {
                try {
                    return cell.getStringCellValue().trim();
                } catch (Exception e) {
                    return BigDecimal.valueOf(cell.getNumericCellValue())
                            .stripTrailingZeros()
                            .toPlainString();
                }
            }
        } catch (Exception ignored) {
        }

        return "";
    }

    private String normalize(String value) {
        if (value == null) return "";

        return value.trim()
                .toLowerCase()
                .replace("&", " and ")
                .replaceAll("[^a-z0-9 ]", " ")
                .replaceAll("\\b(inc|corp|corporation|company|co|ltd|limited|gmbh|sa|ag|spa|group|systems|srl|sas)\\b", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }
}