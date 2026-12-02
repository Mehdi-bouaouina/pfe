package com.leoni.platform.service;

import com.leoni.platform.entity.CocReportOverview;
import com.leoni.platform.entity.CocSupplierRanking;
import com.leoni.platform.repository.CocReportOverviewRepository;
import com.leoni.platform.repository.CocSupplierRankingRepository;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;

@Service
@RequiredArgsConstructor
public class CocReportImportService {

    private final CocReportOverviewRepository overviewRepository;
    private final CocSupplierRankingRepository rankingRepository;

    @Transactional
    public String importCocReport(MultipartFile file, Integer year, String periodLabel) {
        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {
            Sheet sheet = workbook.getSheet("Overview");
            if (sheet == null) {
                throw new RuntimeException("Sheet 'Overview' not found");
            }

            overviewRepository.deleteByYearAndPeriodLabel(year, periodLabel);
            rankingRepository.deleteByYearAndPeriodLabel(year, periodLabel);

            CocReportOverview overview = CocReportOverview.builder()
                    .year(year)
                    .periodLabel(periodLabel)
                    .sourceFileName(file.getOriginalFilename())
                    .importType("MANUAL")
                    .targetPercent(readNumeric(sheet, 0, 9))
                    .asOfDate(readDate(sheet, 1, 7))
                    .totalSuppliers(readInteger(sheet, 3, 7))
                    .acceptedCount(readInteger(sheet, 4, 7))
                    .acceptedSuppliersPercent(readNumeric(sheet, 4, 8))
                    .acceptedSpendPercent(readNumeric(sheet, 4, 9))
                    .ownCocCount(readInteger(sheet, 5, 7))
                    .ownCocSuppliersPercent(readNumeric(sheet, 5, 8))
                    .ownCocSpendPercent(readNumeric(sheet, 5, 9))
                    .rejectedCount(readInteger(sheet, 6, 7))
                    .rejectedSuppliersPercent(readNumeric(sheet, 6, 8))
                    .rejectedSpendPercent(readNumeric(sheet, 6, 9))
                    .inProgressCount(readInteger(sheet, 7, 7))
                    .inProgressSuppliersPercent(readNumeric(sheet, 7, 8))
                    .inProgressSpendPercent(readNumeric(sheet, 7, 9))
                    .build();

            overviewRepository.save(overview);

            int rankingHeaderRow = 9;
            int importedRows = 0;

            for (int r = rankingHeaderRow + 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null) continue;

                String supplierName = getString(row.getCell(2));
                if (supplierName.isBlank()) continue;

                CocSupplierRanking ranking = CocSupplierRanking.builder()
                        .year(year)
                        .periodLabel(periodLabel)
                        .rankingPosition(readInteger(row.getCell(0)))
                        .supplierSpendPercent(readNumeric(row.getCell(1)))
                        .supplierName(supplierName)
                        .alsoKnownAs(getString(row.getCell(3)))
                        .emailContact1(getString(row.getCell(4)))
                        .emailContact2(getString(row.getCell(5)))
                        .acceptanceCocViaNqc(getString(row.getCell(6)))
                        .acceptanceCocViaAriba(getString(row.getCell(7)))
                        .ownCocManualValidation(getString(row.getCell(8)))
                        .rbaCoc(getString(row.getCell(9)))
                        .previousAcceptanceCampaign(getString(row.getCell(10)))
                        .statusText(getString(row.getCell(11)))
                        .automaticStatus(getString(row.getCell(12)))
                        .sourceFileName(file.getOriginalFilename())
                        .importType("MANUAL")
                        .build();

                rankingRepository.save(ranking);
                importedRows++;
            }

            return "COC report imported successfully - ranking rows: " + importedRows;

        } catch (Exception e) {
            throw new RuntimeException("Error importing COC report: " + e.getMessage(), e);
        }
    }

    private BigDecimal readNumeric(Sheet sheet, int rowIndex, int colIndex) {
        Row row = sheet.getRow(rowIndex);
        return row == null ? null : readNumeric(row.getCell(colIndex));
    }

    private Integer readInteger(Sheet sheet, int rowIndex, int colIndex) {
        Row row = sheet.getRow(rowIndex);
        return row == null ? null : readInteger(row.getCell(colIndex));
    }

    private LocalDate readDate(Sheet sheet, int rowIndex, int colIndex) {
        Row row = sheet.getRow(rowIndex);
        if (row == null) return null;
        Cell cell = row.getCell(colIndex);
        if (cell == null) return null;

        if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
            return cell.getDateCellValue().toInstant()
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate();
        }

        return null;
    }

    private BigDecimal readNumeric(Cell cell) {
        try {
            if (cell == null) return null;

            return switch (cell.getCellType()) {
                case NUMERIC -> BigDecimal.valueOf(cell.getNumericCellValue());
                case STRING -> {
                    String value = cell.getStringCellValue();
                    if (value == null || value.trim().isEmpty()) yield null;

                    String cleaned = value
                            .replace("%", "")
                            .replace(",", ".")
                            .replaceAll("[^0-9.\\-]", "")
                            .trim();

                    if (cleaned.isBlank() || cleaned.equals(".") || cleaned.equals("-")) yield null;

                    yield new BigDecimal(cleaned);
                }
                case FORMULA -> BigDecimal.valueOf(cell.getNumericCellValue());
                default -> null;
            };
        } catch (Exception e) {
            return null;
        }
    }

    private Integer readInteger(Cell cell) {
        BigDecimal value = readNumeric(cell);
        return value == null ? null : value.intValue();
    }

    private String getString(Cell cell) {
        if (cell == null) return "";

        try {
            return switch (cell.getCellType()) {
                case STRING -> cell.getStringCellValue() != null ? cell.getStringCellValue().trim() : "";
                case NUMERIC -> BigDecimal.valueOf(cell.getNumericCellValue()).stripTrailingZeros().toPlainString();
                case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
                case FORMULA -> {
                    try {
                        yield cell.getStringCellValue() != null ? cell.getStringCellValue().trim() : "";
                    } catch (Exception e) {
                        yield BigDecimal.valueOf(cell.getNumericCellValue()).stripTrailingZeros().toPlainString();
                    }
                }
                default -> "";
            };
        } catch (Exception e) {
            return "";
        }
    }
}