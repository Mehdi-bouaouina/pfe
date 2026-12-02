package com.leoni.platform.service;

import com.leoni.platform.entity.SupplierCooperationData;
import com.leoni.platform.entity.SupplierSustainability;
import com.leoni.platform.repository.SupplierCooperationDataRepository;
import com.leoni.platform.repository.SupplierSustainabilityRepository;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CooperationImportService {

    private final SupplierCooperationDataRepository cooperationRepository;
    private final SupplierSustainabilityRepository sustainabilityRepository;

    @Transactional
    public String importCooperation(MultipartFile file, Integer year, String periodLabel) {
        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {

            Sheet sheet = workbook.getSheetAt(0);
            if (sheet == null) throw new RuntimeException("No sheet found");

            cooperationRepository.deleteByYearAndPeriodLabel(year, periodLabel);

            int imported = 0;
            int updated = 0;

            for (int i = 5; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                String supplierName = getString(row.getCell(7));
                if (supplierName.isBlank()) continue;

                BigDecimal ghg = getNumber(row.getCell(8));
                BigDecimal renewable = getNumber(row.getCell(9));
                BigDecimal sbti = getNumber(row.getCell(10));
                BigDecimal cdp = getNumber(row.getCell(11));
                BigDecimal csr = getNumber(row.getCell(12));
                BigDecimal cooperation = getNumber(row.getCell(13));
                BigDecimal rating = getNumber(row.getCell(18));
                String comment = getString(row.getCell(17));

                SupplierCooperationData data = SupplierCooperationData.builder()
                        .supplierName(supplierName)
                        .year(year)
                        .periodLabel(periodLabel)
                        .ghgReductionTargets(ghg)
                        .renewableEnergy(renewable)
                        .sbtiVerification(sbti)
                        .cdpScoring(cdp)
                        .csrRequirement(csr)
                        .proactivenessCooperation(cooperation)
                        .rating(rating)
                        .comment(comment)
                        .sourceFileName(file.getOriginalFilename())
                        .importType("MANUAL")
                        .build();

                cooperationRepository.save(data);
                imported++;

                BigDecimal cooperationScore = calculateCooperationScore(rating, cooperation);

                SupplierSustainability entity = findBestMatch(year, periodLabel, supplierName);

                if (entity != null) {
                    entity.setCooperationScore(cooperationScore);
                    recalculate(entity);
                    sustainabilityRepository.save(entity);
                    updated++;
                }
            }

            return "Cooperation file imported successfully - rows: " + imported + ", sustainability updated: " + updated;

        } catch (Exception e) {
            throw new RuntimeException("Error importing cooperation file: " + e.getMessage(), e);
        }
    }

    private BigDecimal calculateCooperationScore(BigDecimal rating, BigDecimal cooperation) {
        if (rating != null && rating.compareTo(BigDecimal.ZERO) > 0) {
            return rating.multiply(BigDecimal.TEN).setScale(2, RoundingMode.HALF_UP);
        }

        if (cooperation != null) {
            return cooperation.multiply(BigDecimal.TEN).setScale(2, RoundingMode.HALF_UP);
        }

        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
    }

    private void recalculate(SupplierSustainability entity) {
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

        List<SupplierSustainability> all =
                sustainabilityRepository.findByYearAndPeriodLabelOrderBySupplierNameAsc(year, periodLabel);

        for (SupplierSustainability s : all) {
            String dbName = normalize(s.getSupplierName());

            if (dbName.equals(normalized)
                    || dbName.contains(normalized)
                    || normalized.contains(dbName)) {
                return s;
            }
        }

        return null;
    }

    private BigDecimal value(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private BigDecimal getNumber(Cell cell) {
        if (cell == null) return BigDecimal.ZERO;

        try {
            if (cell.getCellType() == CellType.NUMERIC) {
                return BigDecimal.valueOf(cell.getNumericCellValue());
            }

            if (cell.getCellType() == CellType.STRING) {
                String v = cell.getStringCellValue()
                        .replace(",", ".")
                        .replaceAll("[^0-9.\\-]", "")
                        .trim();

                if (v.isBlank()) return BigDecimal.ZERO;
                return new BigDecimal(v);
            }

            if (cell.getCellType() == CellType.FORMULA) {
                return BigDecimal.valueOf(cell.getNumericCellValue());
            }

        } catch (Exception ignored) {
        }

        return BigDecimal.ZERO;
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