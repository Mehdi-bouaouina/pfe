package com.leoni.platform.service;

import com.github.pjfanning.xlsx.StreamingReader;
import com.leoni.platform.dto.NewImdsSapImportResultDto;
import com.leoni.platform.entity.NewImdsSapData;
import com.leoni.platform.entity.SourceType;
import com.leoni.platform.repository.NewImdsSapDataRepository;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.util.IOUtils;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.*;

@Service
@RequiredArgsConstructor
public class NewImdsSapImportService {

    private final NewImdsSapDataRepository repository;
    private static final int BATCH_SIZE = 500;

    public NewImdsSapImportResultDto importFile(MultipartFile file, SourceType sourceType) {
        validateExcelFile(file);

        int importedRows = 0;

        try (
                InputStream is = file.getInputStream();
                Workbook workbook = openWorkbook(file, is)
        ) {
            DataFormatter formatter = new DataFormatter();
            List<NewImdsSapData> batch = new ArrayList<>();

            for (Sheet sheet : workbook) {

                Row headerRow = null;
                Map<String, Integer> headers = new LinkedHashMap<>();

                int partIndex = -1;
                int metalIndex = -1;
                int weightIndex = -1;

                boolean headerFound = false;

                for (Row row : sheet) {
                    if (row == null) continue;

                    if (!headerFound) {
                        String rowText = getRowText(row, formatter);

                        boolean hasPart = rowText.contains("part")
                                || rowText.contains("material")
                                || rowText.contains("pn")
                                || rowText.contains("number");

                        boolean hasWeight = rowText.contains("weight")
                                || rowText.contains("mass")
                                || rowText.contains("qty")
                                || rowText.contains("quantity");

                        if (hasPart && hasWeight) {
                            headerRow = row;
                            headers = buildHeaderMap(headerRow, formatter);

                            partIndex = findColumn(headers, "part", "material", "pn", "number");
                            metalIndex = findColumn(headers, "metal", "substance", "basic substance");
                            weightIndex = findColumn(headers, "weight", "mass", "qty", "quantity");

                            if (partIndex < 0 || weightIndex < 0) {
                                break;
                            }

                            headerFound = true;
                        }

                        continue;
                    }

                    String detectedMetal = detectMetal(file.getOriginalFilename(), sheet.getSheetName());

                    String partNumber = getCell(row, partIndex, formatter);
                    String metalName = metalIndex >= 0 ? getCell(row, metalIndex, formatter) : detectedMetal;
                    String rawWeight = getCell(row, weightIndex, formatter);

                    if (isBlank(partNumber) || isBlank(rawWeight)) continue;

                    if (isBlank(metalName)) {
                        metalName = detectedMetal;
                    }

                    if (isBlank(metalName)) continue;

                    Double weight = parseNumber(rawWeight);
                    if (weight == null || weight == 0) continue;

                    batch.add(NewImdsSapData.builder()
                            .partNumber(partNumber.trim())
                            .metalName(normalizeMetalName(metalName))
                            .weight(weight)
                            .sourceType(sourceType)
                            .sourceFileName(file.getOriginalFilename())
                            .build());

                    importedRows++;

                    if (batch.size() >= BATCH_SIZE) {
                        repository.saveAll(batch);
                        batch.clear();
                    }
                }
            }

            if (!batch.isEmpty()) {
                repository.saveAll(batch);
            }

            return NewImdsSapImportResultDto.builder()
                    .message("File imported successfully")
                    .fileName(file.getOriginalFilename())
                    .sourceType(sourceType.name())
                    .importedRows(importedRows)
                    .build();

        } catch (Exception e) {
            throw new RuntimeException("Import failed: " + e.getMessage(), e);
        }
    }

    private Workbook openWorkbook(MultipartFile file, InputStream is) throws Exception {
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();

        IOUtils.setByteArrayMaxOverride(700_000_000);

        if (name.endsWith(".xlsx")) {
            return StreamingReader.builder()
                    .rowCacheSize(200)
                    .bufferSize(8192)
                    .open(is);
        }

        return WorkbookFactory.create(is);
    }

    private String getRowText(Row row, DataFormatter formatter) {
        StringBuilder text = new StringBuilder();

        for (Cell cell : row) {
            text.append(" ")
                    .append(normalize(formatter.formatCellValue(cell)));
        }

        return text.toString();
    }

    private Map<String, Integer> buildHeaderMap(Row headerRow, DataFormatter formatter) {
        Map<String, Integer> headers = new LinkedHashMap<>();

        for (Cell cell : headerRow) {
            String value = normalize(formatter.formatCellValue(cell));
            if (!isBlank(value)) {
                headers.put(value, cell.getColumnIndex());
            }
        }

        return headers;
    }

    private int findColumn(Map<String, Integer> headers, String... keywords) {
        for (Map.Entry<String, Integer> entry : headers.entrySet()) {
            String header = entry.getKey();

            for (String keyword : keywords) {
                if (header.contains(normalize(keyword))) {
                    return entry.getValue();
                }
            }
        }

        return -1;
    }

    private String getCell(Row row, int index, DataFormatter formatter) {
        if (row == null || index < 0) return "";
        Cell cell = row.getCell(index);
        if (cell == null) return "";
        return formatter.formatCellValue(cell).trim();
    }

    private Double parseNumber(String value) {
        if (value == null) return null;

        try {
            String cleaned = value.trim()
                    .replace("kg", "")
                    .replace("KG", "")
                    .replace("g", "")
                    .replace("G", "")
                    .replace("%", "")
                    .replace("\u00A0", "")
                    .replace("\u202F", "")
                    .replace(" ", "")
                    .trim();

            if (cleaned.isEmpty() || cleaned.startsWith("#")) return null;

            if (cleaned.contains(",") && cleaned.contains(".")) {
                cleaned = cleaned.replace(".", "").replace(",", ".");
            } else if (cleaned.contains(",")) {
                cleaned = cleaned.replace(",", ".");
            }

            return Double.parseDouble(cleaned);
        } catch (Exception e) {
            return null;
        }
    }

    private String detectMetal(String fileName, String sheetName) {
        String value = normalize((fileName == null ? "" : fileName) + " " + (sheetName == null ? "" : sheetName));

        if (value.contains("copper") || value.contains("cu")) return "COPPER";
        if (value.contains("silver") || value.contains("ag")) return "SILVER";
        if (value.contains("gold") || value.contains("au")) return "GOLD";
        if (value.contains("zinc") || value.contains("zn")) return "ZINC";
        if (value.contains("tin") || value.contains("sn")) return "SN";
        if (value.contains("aluminium") || value.contains("aluminum") || value.contains(" al ")) return "ALUMINIUM";

        return "";
    }

    private String normalizeMetalName(String metal) {
        if (metal == null) return "";

        String value = metal.trim().toUpperCase(Locale.ROOT);

        if (value.equals("TIN")) return "SN";
        if (value.equals("AL") || value.equals("ALUMINUM")) return "ALUMINIUM";
        if (value.equals("CU")) return "COPPER";
        if (value.equals("AG")) return "SILVER";
        if (value.equals("AU")) return "GOLD";
        if (value.equals("ZN")) return "ZINC";

        return value;
    }

    private String normalize(String value) {
        if (value == null) return "";

        return value.toLowerCase(Locale.ROOT)
                .replace("%", "")
                .replace("-", " ")
                .replace("_", " ")
                .replace("/", " ")
                .replace(".", " ")
                .replace("(", " ")
                .replace(")", " ")
                .replace(":", " ")
                .replace("&", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private void validateExcelFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new RuntimeException("Excel file is empty");
        }

        String name = file.getOriginalFilename();

        if (name == null || (!name.toLowerCase().endsWith(".xlsx")
                && !name.toLowerCase().endsWith(".xls"))) {
            throw new RuntimeException("Only Excel files are allowed");
        }
    }
}