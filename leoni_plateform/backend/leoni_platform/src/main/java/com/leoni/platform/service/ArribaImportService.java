package com.leoni.platform.service;

import com.leoni.platform.entity.ArribaRawData;
import com.leoni.platform.repository.ArribaRawDataRepository;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ArribaImportService {

    private final ArribaRawDataRepository repository;

    public String importArriba(MultipartFile file, Integer year, String periodLabel) {
        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {

            Sheet sheet = workbook.getSheetAt(0);
            if (sheet == null) {
                throw new RuntimeException("No sheet found in Arriba file");
            }

            repository.deleteByYearAndPeriodLabel(year, periodLabel);

            int importedRows = 0;
            int skippedRows = 0;
            String currentSupplier = "";

            for (int i = 0; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) {
                    continue;
                }

                List<String> values = getNonEmptyValues(row);
                if (values.isEmpty()) {
                    skippedRows++;
                    continue;
                }

                String rowText = normalize(String.join(" | ", values));

                if (shouldSkipRow(rowText)) {
                    skippedRows++;
                    continue;
                }

                // supplier header/block
                if (values.size() == 1) {
                    String singleValue = cleanText(values.get(0));

                    if (looksLikeUsefulText(singleValue)) {
                        currentSupplier = singleValue;
                    }

                    ArribaRawData entity = ArribaRawData.builder()
                            .year(year)
                            .periodLabel(periodLabel)
                            .rowNumberExcel(i + 1)
                            .supplierName(cleanText(currentSupplier))
                            .surveyName("")
                            .sectionName("")
                            .questionText("")
                            .answerText("")
                            .statusText("")
                            .respondent("")
                            .sourceFileName(file.getOriginalFilename())
                            .importType("MANUAL")
                            .build();

                    repository.save(entity);
                    importedRows++;
                    continue;
                }

                ArribaRawData entity = mapRowToEntity(
                        values,
                        currentSupplier,
                        year,
                        periodLabel,
                        file.getOriginalFilename(),
                        i + 1
                );

                if (isReallyEmpty(entity)) {
                    skippedRows++;
                    continue;
                }

                if (!isBlank(entity.getSupplierName())) {
                    currentSupplier = entity.getSupplierName();
                }

                repository.save(entity);
                importedRows++;
            }

            return "Arriba raw data imported successfully - rows: " + importedRows + ", skipped: " + skippedRows;

        } catch (Exception e) {
            throw new RuntimeException("Error importing Arriba file: " + e.getMessage(), e);
        }
    }

    private ArribaRawData mapRowToEntity(
            List<String> values,
            String currentSupplier,
            Integer year,
            String periodLabel,
            String sourceFileName,
            int rowNumberExcel
    ) {
        String supplierName = !isBlank(currentSupplier) ? currentSupplier : "";
        String surveyName = "";
        String sectionName = "";
        String questionText = "";
        String answerText = "";
        String statusText = "";
        String respondent = "";

        // Pattern observed:
        // [report title, survey code, supplier name, ACM code, numeric respondent]
        if (values.size() >= 3 && isReportTitle(values.get(0)) && isSurveyCode(values.get(1))) {
            surveyName = cleanText(values.get(1));
            supplierName = cleanText(values.get(2));

            if (values.size() >= 4) {
                answerText = cleanText(values.get(3));
            }

            if (values.size() >= 5) {
                respondent = cleanText(values.get(4));
            }

            return ArribaRawData.builder()
                    .year(year)
                    .periodLabel(periodLabel)
                    .rowNumberExcel(rowNumberExcel)
                    .supplierName(cleanText(supplierName))
                    .surveyName(cleanText(surveyName))
                    .sectionName("")
                    .questionText("")
                    .answerText(cleanText(answerText))
                    .statusText("")
                    .respondent(cleanText(respondent))
                    .sourceFileName(sourceFileName)
                    .importType("MANUAL")
                    .build();
        }

        // Fallback: store first available values without overthinking
        if (!values.isEmpty() && isBlank(supplierName) && looksLikeUsefulText(values.get(0))) {
            supplierName = cleanText(values.get(0));
        }

        if (values.size() >= 2) {
            surveyName = cleanText(values.get(1));
        }

        if (values.size() >= 3) {
            questionText = cleanText(values.get(2));
        }

        if (values.size() >= 4) {
            answerText = cleanText(values.get(3));
        }

        if (values.size() >= 5) {
            respondent = cleanText(values.get(4));
        }

        if (values.size() >= 6) {
            statusText = cleanText(values.get(5));
        }

        if (values.size() >= 7) {
            sectionName = cleanText(values.get(6));
        }

        return ArribaRawData.builder()
                .year(year)
                .periodLabel(periodLabel)
                .rowNumberExcel(rowNumberExcel)
                .supplierName(cleanText(supplierName))
                .surveyName(cleanText(surveyName))
                .sectionName(cleanText(sectionName))
                .questionText(cleanText(questionText))
                .answerText(cleanText(answerText))
                .statusText(cleanText(statusText))
                .respondent(cleanText(respondent))
                .sourceFileName(sourceFileName)
                .importType("MANUAL")
                .build();
    }

    private List<String> getNonEmptyValues(Row row) {
        List<String> values = new ArrayList<>();
        if (row == null) return values;

        int lastCell = row.getLastCellNum();
        if (lastCell < 0) return values;

        for (int i = 0; i < lastCell; i++) {
            String value = cleanText(getCellValue(row.getCell(i)));
            if (!value.isBlank()) {
                values.add(value);
            }
        }

        return values;
    }

    private boolean shouldSkipRow(String rowText) {
        String normalized = normalize(rowText);

        return normalized.isBlank()
                || normalized.contains("generated by")
                || normalized.contains("page ");
    }

    private boolean looksLikeUsefulText(String value) {
        return !isBlank(value)
                && !isReportTitle(value)
                && !normalize(value).contains("generated by")
                && !normalize(value).contains("page ");
    }

    private String getCellValue(Cell cell) {
        if (cell == null) return "";

        try {
            return switch (cell.getCellType()) {
                case STRING -> cell.getStringCellValue() != null ? cell.getStringCellValue().trim() : "";
                case NUMERIC -> {
                    double value = cell.getNumericCellValue();
                    if (value == Math.floor(value)) {
                        yield String.valueOf((long) value);
                    }
                    yield String.valueOf(value);
                }
                case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
                case FORMULA -> {
                    try {
                        yield cell.getStringCellValue() != null ? cell.getStringCellValue().trim() : "";
                    } catch (Exception e) {
                        try {
                            double value = cell.getNumericCellValue();
                            if (value == Math.floor(value)) {
                                yield String.valueOf((long) value);
                            }
                            yield String.valueOf(value);
                        } catch (Exception ex) {
                            yield "";
                        }
                    }
                }
                case BLANK -> "";
                default -> "";
            };
        } catch (Exception e) {
            return "";
        }
    }

    private String cleanText(String value) {
        if (value == null) return "";
        return value
                .replace('\u00A0', ' ')
                .replaceAll("\\s+", " ")
                .trim();
    }

    private String normalize(String value) {
        if (value == null) return "";
        return cleanText(value)
                .toLowerCase()
                .replace("é", "e")
                .replace("è", "e")
                .replace("ê", "e");
    }

    private boolean isReportTitle(String value) {
        String v = normalize(value);
        return v.contains("supplier management questionnaire response report");
    }

    private boolean isSurveyCode(String value) {
        if (isBlank(value)) return false;
        return value.matches("^[sS]\\d{6,}$");
    }

    private boolean isReallyEmpty(ArribaRawData entity) {
        return isBlank(entity.getSupplierName())
                && isBlank(entity.getSurveyName())
                && isBlank(entity.getSectionName())
                && isBlank(entity.getQuestionText())
                && isBlank(entity.getAnswerText())
                && isBlank(entity.getStatusText())
                && isBlank(entity.getRespondent());
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}