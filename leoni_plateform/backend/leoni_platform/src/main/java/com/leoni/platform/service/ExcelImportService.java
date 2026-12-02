package com.leoni.platform.service;

import com.github.pjfanning.xlsx.StreamingReader;
import com.leoni.platform.dto.ExcelImportResultDto;
import com.leoni.platform.entity.*;
import com.leoni.platform.repository.MetalAccountSummaryRepository;
import com.leoni.platform.repository.MetalDetailRepository;
import com.leoni.platform.repository.PartMetalAccountDetailRepository;
import com.leoni.platform.repository.PartRepository;
import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import com.leoni.platform.repository.PartMetalGlobalRepository;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.*;

@Service
public class ExcelImportService {

    private static final int BATCH_SIZE = 20;


    private static final List<String> ACCOUNTS = List.of(
            "ACG", "TRUCKS & POWERTRAIN", "OEM SUPPLIERS", "OFF-ROAD",
            "JLR", "MB", "VW", "RN", "BMW", "STELLANTIS", "VOLVO"
    );

    private final PartRepository partRepository;
    private final MetalDetailRepository metalDetailRepository;
    private final MetalAccountSummaryRepository summaryRepository;
    private final PartMetalAccountDetailRepository partMetalAccountDetailRepository;
    private final PartMetalGlobalRepository partMetalGlobalRepository;
    private final SupplierService supplierService;
    private final CategoryService categoryService;
    private final PartsDashboardSummaryService partsDashboardSummaryService;


    public ExcelImportService(
            PartRepository partRepository,
            MetalDetailRepository metalDetailRepository,
            MetalAccountSummaryRepository summaryRepository,
            PartMetalAccountDetailRepository partMetalAccountDetailRepository,
            PartMetalGlobalRepository partMetalGlobalRepository,
            SupplierService supplierService,
            CategoryService categoryService,
            PartsDashboardSummaryService partsDashboardSummaryService
    ) {
        this.partRepository = partRepository;
        this.metalDetailRepository = metalDetailRepository;
        this.summaryRepository = summaryRepository;
        this.partMetalAccountDetailRepository = partMetalAccountDetailRepository;
        this.supplierService = supplierService;
        this.categoryService = categoryService;
        this.partMetalGlobalRepository = partMetalGlobalRepository;
        this.partsDashboardSummaryService = partsDashboardSummaryService;
    }

    public ExcelImportResultDto importMainExcel(MultipartFile file) {
        validateExcelFile(file);
        System.out.println("🚀 START STREAMING IMPORT: " + file.getOriginalFilename());

        Map<String, Double> sapTotals = initAccountTotals();
        Map<String, Double> imdsTotals = initAccountTotals();

        int importedParts = 0;
        int importedMetals = 0;
        int importedAccountDetails = 0;

        try (
                InputStream is = file.getInputStream();
                Workbook workbook = StreamingReader.builder()
                        .rowCacheSize(500)
                        .bufferSize(8192)
                        .open(is)
        ) {
            DataFormatter formatter = new DataFormatter();
            Sheet sheet = findSupplierSheet(workbook);
            if (sheet == null) throw new RuntimeException("Supplier sheet not found");

            Iterator<Row> rows = sheet.iterator();
            Row headerRow = null;

            while (rows.hasNext()) {
                Row row = rows.next();
                if (row != null && row.getRowNum() == 1) {
                    headerRow = row;
                    break;
                }
            }

            if (headerRow == null) throw new RuntimeException("Header row not found");

            List<HeaderCell> headerCells = buildHeaderCells(headerRow, formatter);
            Map<String, Integer> headers = buildHeaderMap(headerCells);

            String metal = detectMetal(headers, file.getOriginalFilename());
            if ("UNKNOWN".equals(metal)) throw new RuntimeException("Unable to detect metal");

            String normalizedMetal = normalizeMetalName(metal);

            int imdsKgIndex = findImdsKgIndex(headerCells);
            if (imdsKgIndex < 0) throw new RuntimeException("IMDS Weight Kg/1Pc column not found");

            Map<String, Integer> sapAccountIndexes = findAccountIndexesBeforeImds(headerCells, imdsKgIndex);
            Map<String, Integer> imdsAccountIndexes = findAccountIndexesAfterImds(headerCells, imdsKgIndex);

            System.out.println("🧹 Cleaning old data for: " + normalizedMetal);
            metalDetailRepository.deleteByMetalNameIgnoreCase(normalizedMetal);
            partMetalAccountDetailRepository.deleteByMetalNameIgnoreCase(normalizedMetal);

            Map<String, Supplier> supplierCache = new HashMap<>();
            Map<String, Category> categoryCache = new HashMap<>();

            List<Part> partsBatch = new ArrayList<>();
            List<MetalDetail> metalsBatch = new ArrayList<>();
            List<PartMetalAccountDetail> detailsBatch = new ArrayList<>();
            List<PartMetalGlobal> globalsBatch = new ArrayList<>();

            int scannedRows = 0;

            while (rows.hasNext()) {
                Row row = rows.next();
                if (row == null || isRowEmpty(row, formatter)) continue;

                scannedRows++;

                if (scannedRows % 1000 == 0) {
                    System.out.println("⏳ Processing rows: " + scannedRows);
                }

                String partNumber = firstNonBlank(
                        getCell(row, headers, "partnumber", formatter),
                        getCell(row, headers, "part number", formatter),
                        getCell(row, headers, "leoni p-number", formatter),
                        getCell(row, headers, "leoni p number", formatter)
                );

                if (isBlank(partNumber)) continue;
                partNumber = partNumber.trim();

                double sapSum = readAccountSum(row, sapAccountIndexes, formatter, sapTotals);
                double imdsSum = readAccountSum(row, imdsAccountIndexes, formatter, imdsTotals);

                Part part = new Part();
                part.setPartNumber(partNumber);
                part.setFileType(FileType.COMMERCIAL);
                // 🔥 GLOBAL IMDS g/pc (Copper)
                // 🧪 DEBUG (مهم توّا)
                System.out.println("RAW copper = " +
                        getCellContains(row, headerCells, formatter, "copper", "weight", "g", "pc", "imds")
                );

// 🔥 GLOBAL
                Double copperG = parseNumber(
                        getCellContains(row, headerCells, formatter, "copper", "weight", "g", "pc", "imds")
                );

                // 🔥 GLOBAL IMDS g/pc لكل metals
                Map<String, String[]> metalsMap = new HashMap<>();

                metalsMap.put("COPPER", new String[]{"copper", "weight"});
                metalsMap.put("GOLD", new String[]{"gold", "weight"});
                metalsMap.put("SILVER", new String[]{"silver", "weight"});
                metalsMap.put("ZINC", new String[]{"zinc", "weight"});
                metalsMap.put("SN", new String[]{"tin", "weight"});
                metalsMap.put("ALUMINIUM", new String[]{"aluminium", "weight"});

                for (Map.Entry<String, String[]> entry : metalsMap.entrySet()) {

                    String metalName = entry.getKey();
                    String[] keywords = entry.getValue();

                    Double gValue = parseNumber(
                            getCellContains(row, headerCells, formatter,
                                    keywords[0], "weight", "g", "pc", "imds"
                            )
                    );

                    if (gValue != null && gValue != 0) {

                        PartMetalGlobal global = new PartMetalGlobal();
                        global.setPart(part);
                        global.setMetalName(metalName);
                        global.setSourceType(SourceType.TECHNICAL);
                        global.setGPerPc(gValue);
                        global.setKgPerPc(gValue / 1000);

                        globalsBatch.add(global);
                    }
                }

                part.setLeoniPNumber(firstNonBlank(
                        getCell(row, headers, "leoni p-number", formatter),
                        getCell(row, headers, "leoni p number", formatter)
                ));

                part.setSystemName(getCell(row, headers, "system", formatter));

                part.setPartName(firstNonBlank(
                        getCell(row, headers, "part name", formatter),
                        getCell(row, headers, "partname", formatter),
                        getCell(row, headers, "system", formatter)
                ));

                part.setPlant(getCell(row, headers, "plant", formatter));
                part.setRegion(getCell(row, headers, "region", formatter));

                part.setSupplierPn(firstNonBlank(
                        getCell(row, headers, "supplier pn", formatter),
                        getCell(row, headers, "supplierpn", formatter)
                ));

                part.setMaterialGroup(firstNonBlank(
                        getCell(row, headers, "materialgroup", formatter),
                        getCell(row, headers, "material group", formatter)
                ));

                Double quantityValue = parseNumber(firstNonBlank(
                        getCell(row, headers, "quantity", formatter),
                        getCell(row, headers, "qty", formatter),
                        getCell(row, headers, "quantite", formatter),
                        getRawCell(row, 9, formatter)
                ));
                part.setQuantity(quantityValue);

                part.setMdmNumber(firstNonBlank(
                        getCell(row, headers, "mdm-number", formatter),
                        getCell(row, headers, "mdm number", formatter)
                ));

                part.setStatus("IMPORTED");
                part.setAccount(null);

                String categoryNameValue = getCell(row, headers, "category", formatter);
                if (isBlank(categoryNameValue)) {
                    categoryNameValue = part.getMaterialGroup();
                }

                if (!isBlank(categoryNameValue)) {
                    final String finalCategoryName = categoryNameValue.trim();
                    String key = finalCategoryName.toUpperCase(Locale.ROOT);

                    Category category = categoryCache.computeIfAbsent(
                            key,
                            k -> categoryService.getOrCreate(finalCategoryName)
                    );

                    part.setCategory(category);
                }

                String supplierNumber = firstNonBlank(
                        getCell(row, headers, "supplier number", formatter),
                        getCell(row, headers, "suppliernumber", formatter)
                );

                String supplierName = firstNonBlank(
                        getCell(row, headers, "supplier name", formatter),
                        getCell(row, headers, "suppliername", formatter)
                );

                String motherCompany = firstNonBlank(
                        getCell(row, headers, "mothercompany", formatter),
                        getCell(row, headers, "mother company", formatter)
                );

                if (!isBlank(supplierNumber)) {
                    final String finalSupplierNumber = supplierNumber.trim();
                    final String finalSupplierName = trimToNull(supplierName);
                    final String finalMotherCompany = trimToNull(motherCompany);
                    final String finalRegion = trimToNull(part.getRegion());

                    String key = finalSupplierNumber.toUpperCase(Locale.ROOT);

                    Supplier supplier = supplierCache.computeIfAbsent(
                            key,
                            k -> supplierService.getOrCreate(
                                    finalSupplierNumber,
                                    finalSupplierName,
                                    finalMotherCompany,
                                    finalRegion
                            )
                    );

                    part.setSupplier(supplier);
                }

                partsBatch.add(part);

                if (sapSum > 0) {
                    metalsBatch.add(buildMetal(part, normalizedMetal, sapSum, SourceType.COMMERCIAL));
                }

                if (imdsSum > 0) {
                    metalsBatch.add(buildMetal(part, normalizedMetal, imdsSum, SourceType.TECHNICAL));
                }

                for (String account : ACCOUNTS) {
                    detailsBatch.add(buildAccountDetail(
                            part,
                            normalizedMetal,
                            account,
                            SourceType.COMMERCIAL,
                            getRawCell(row, sapAccountIndexes.get(account), formatter)
                    ));

                    detailsBatch.add(buildAccountDetail(
                            part,
                            normalizedMetal,
                            account,
                            SourceType.TECHNICAL,
                            getRawCell(row, imdsAccountIndexes.get(account), formatter)
                    ));
                }

                if (partsBatch.size() >= BATCH_SIZE) {
                    importedParts += partsBatch.size();
                    importedMetals += metalsBatch.size();
                    importedAccountDetails += detailsBatch.size();

                    partRepository.saveAll(partsBatch);
                    metalDetailRepository.saveAll(metalsBatch);
                    partMetalAccountDetailRepository.saveAll(detailsBatch);
                    partMetalGlobalRepository.saveAll(globalsBatch);

                    partsBatch.clear();
                    metalsBatch.clear();
                    detailsBatch.clear();
                    globalsBatch.clear();

                    System.out.println("✅ Batch saved - parts: " + importedParts);
                }
            }

            if (!partsBatch.isEmpty()) {
                importedParts += partsBatch.size();
                importedMetals += metalsBatch.size();
                importedAccountDetails += detailsBatch.size();

                partRepository.saveAll(partsBatch);
                metalDetailRepository.saveAll(metalsBatch);
                partMetalAccountDetailRepository.saveAll(detailsBatch);
                partMetalGlobalRepository.saveAll(globalsBatch);

                System.out.println("✅ Final batch saved - parts: " + importedParts);
            }

            saveSummary(normalizedMetal, sapTotals, SourceType.COMMERCIAL, file.getOriginalFilename());
            saveSummary(normalizedMetal, imdsTotals, SourceType.TECHNICAL, file.getOriginalFilename());
            partsDashboardSummaryService.refresh();

            System.out.println("✅ STREAMING IMPORT DONE");
            System.out.println("✅ Parts: " + importedParts);
            System.out.println("✅ Metals: " + importedMetals);
            System.out.println("✅ Account details: " + importedAccountDetails);

            return new ExcelImportResultDto(
                    "Excel imported successfully",
                    "METALS - " + normalizedMetal,
                    importedParts,
                    importedMetals
            );

        } catch (Exception e) {
            throw new RuntimeException("Import failed: " + e.getMessage(), e);
        }
    }

    private MetalDetail buildMetal(Part part, String metalName, Double weight, SourceType sourceType) {
        MetalDetail detail = new MetalDetail();
        detail.setPart(part);
        detail.setMetalName(normalizeMetalName(metalName));
        detail.setWeight(weight);
        detail.setSourceType(sourceType);
        return detail;
    }

    private String getCellContains(Row row, List<HeaderCell> headers, DataFormatter formatter, String... keywords) {
        for (HeaderCell cell : headers) {
            boolean ok = true;

            for (String keyword : keywords) {
                if (!cell.name.contains(normalize(keyword))) {
                    ok = false;
                    break;
                }
            }

            if (ok) {
                return getRawCell(row, cell.index, formatter);
            }
        }

        return null;
    }

    private PartMetalAccountDetail buildAccountDetail(
            Part part,
            String metalName,
            String accountName,
            SourceType sourceType,
            String rawValue
    ) {
        PartMetalAccountDetail detail = new PartMetalAccountDetail();

        detail.setPart(part);
        detail.setMetalName(normalizeMetalName(metalName));
        detail.setAccountName(accountName);
        detail.setSourceType(sourceType);

        String cleanRaw = rawValue == null ? null : rawValue.trim();
        detail.setRawValue(cleanRaw);

        if (cleanRaw == null || cleanRaw.isEmpty() || cleanRaw.startsWith("#")) {
            detail.setValue(null);
            detail.setAvailable(false);
        } else {
            Double value = parseNumber(cleanRaw);
            detail.setValue(value);
            detail.setAvailable(value != null);
        }

        return detail;
    }

    private void saveSummary(String metal, Map<String, Double> totals, SourceType sourceType, String fileName) {
        int month = LocalDate.now().getMonthValue();
        int year = LocalDate.now().getYear();
        String normalizedMetal = normalizeMetalName(metal);

        summaryRepository.deleteByMetalNameIgnoreCaseAndSourceTypeAndPeriodMonthAndPeriodYear(
                normalizedMetal, sourceType, month, year
        );

        List<MetalAccountSummary> summaries = new ArrayList<>();

        for (String account : ACCOUNTS) {
            double total = totals.getOrDefault(account, 0.0);
            if (total <= 0) continue;

            MetalAccountSummary summary = new MetalAccountSummary();
            summary.setMetalName(normalizedMetal);
            summary.setAccountName(account);
            summary.setSourceType(sourceType);
            summary.setTotalWeight(total);
            summary.setPeriodMonth(month);
            summary.setPeriodYear(year);
            summary.setSourceFileName(fileName);

            summaries.add(summary);
        }

        summaryRepository.saveAll(summaries);
    }

    private double readAccountSum(
            Row row,
            Map<String, Integer> indexes,
            DataFormatter formatter,
            Map<String, Double> totals
    ) {
        double sum = 0.0;

        for (String account : ACCOUNTS) {
            Integer index = indexes.get(account);
            Double value = readNumeric(row, index, formatter);

            if (value != null && value > 0) {
                sum += value;
                totals.put(account, totals.getOrDefault(account, 0.0) + value);
            }
        }

        return sum;
    }

    private String getRawCell(Row row, Integer index, DataFormatter formatter) {
        if (row == null || index == null) return null;

        Cell cell = row.getCell(index);
        if (cell == null) return null;

        try {
            if (cell.getCellType() == CellType.NUMERIC) {
                return String.valueOf(cell.getNumericCellValue());
            }

            if (cell.getCellType() == CellType.FORMULA) {
                try {
                    return String.valueOf(cell.getNumericCellValue());
                } catch (Exception e) {
                    return cell.getStringCellValue();
                }
            }

            String value = formatter.formatCellValue(cell);
            return value == null ? null : value.trim();

        } catch (Exception e) {
            return null;
        }
    }

    private Map<String, Double> initAccountTotals() {
        Map<String, Double> totals = new LinkedHashMap<>();
        for (String account : ACCOUNTS) {
            totals.put(account, 0.0);
        }
        return totals;
    }

    private List<HeaderCell> buildHeaderCells(Row headerRow, DataFormatter formatter) {
        List<HeaderCell> cells = new ArrayList<>();

        for (Cell cell : headerRow) {
            String value = getRawCell(headerRow, cell.getColumnIndex(), formatter);
            if (!isBlank(value)) {
                cells.add(new HeaderCell(normalize(value), cell.getColumnIndex()));
            }
        }

        cells.sort(Comparator.comparingInt(h -> h.index));
        return cells;
    }

    private Map<String, Integer> buildHeaderMap(List<HeaderCell> cells) {
        Map<String, Integer> map = new HashMap<>();

        for (HeaderCell cell : cells) {
            map.putIfAbsent(cell.name, cell.index);
        }

        return map;
    }

    private int findImdsKgIndex(List<HeaderCell> cells) {
        for (HeaderCell cell : cells) {
            String h = cell.name;
            boolean hasWeight = h.contains("weight");
            boolean hasKg = h.contains("kg");
            boolean hasOnePc = h.contains("1pc") || h.contains("1 pc") || h.contains("pc");

            if (hasWeight && hasKg && hasOnePc) {
                return cell.index;
            }
        }

        return -1;
    }

    private Map<String, Integer> findAccountIndexesBeforeImds(List<HeaderCell> cells, int imdsKgIndex) {
        Map<String, Integer> result = new LinkedHashMap<>();

        for (String account : ACCOUNTS) {
            Integer found = null;

            for (HeaderCell cell : cells) {
                if (cell.index >= imdsKgIndex) break;
                if (isAccountHeader(cell.name, account)) found = cell.index;
            }

            result.put(account, found);
        }

        return result;
    }

    private Map<String, Integer> findAccountIndexesAfterImds(List<HeaderCell> cells, int imdsKgIndex) {
        Map<String, Integer> result = new LinkedHashMap<>();

        for (String account : ACCOUNTS) {
            Integer found = null;

            for (HeaderCell cell : cells) {
                if (cell.index <= imdsKgIndex) continue;
                if (isAccountHeader(cell.name, account)) {
                    found = cell.index;
                    break;
                }
            }

            result.put(account, found);
        }

        return result;
    }

    private boolean isAccountHeader(String header, String accountName) {
        String account = normalize(accountName);

        return header.equals(account)
                || ("ACG".equals(accountName) && header.equals("acg"))
                || ("TRUCKS & POWERTRAIN".equals(accountName) && header.contains("trucks") && header.contains("powertrain"))
                || ("OEM SUPPLIERS".equals(accountName) && header.contains("oem"))
                || ("OFF-ROAD".equals(accountName) && header.contains("off road"))
                || ("JLR".equals(accountName) && header.contains("jlr"))
                || ("MB".equals(accountName) && header.equals("mb"))
                || ("VW".equals(accountName) && header.equals("vw"))
                || ("RN".equals(accountName) && header.equals("rn"))
                || ("BMW".equals(accountName) && header.equals("bmw"))
                || ("STELLANTIS".equals(accountName) && header.contains("stellantis"))
                || ("VOLVO".equals(accountName) && header.contains("volvo"));
    }

    private String getCell(Row row, Map<String, Integer> headers, String header, DataFormatter formatter) {
        Integer index = headers.get(normalize(header));
        if (index == null) return null;

        return getRawCell(row, index, formatter);
    }

    private Double readNumeric(Row row, Integer index, DataFormatter formatter) {
        String raw = getRawCell(row, index, formatter);
        return parseNumber(raw);
    }

    private Double parseNumber(String value) {
        if (value == null) return null;

        try {
            String cleaned = value.trim();
            if (cleaned.isEmpty() || cleaned.startsWith("#")) return null;

            cleaned = cleaned
                    .replace("kg", "")
                    .replace("KG", "")
                    .replace("g", "")
                    .replace("G", "")
                    .replace("%", "")
                    .replace("pcs", "")
                    .replace("pc", "")
                    .replace("\u00A0", "")
                    .replace("\u202F", "")
                    .replace(" ", "")
                    .trim();

            if (cleaned.isEmpty()) return null;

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

    private String detectMetal(Map<String, Integer> headers, String fileName) {
        String name = normalize(fileName == null ? "" : fileName);

        if (name.contains("silver")) return "SILVER";
        if (name.contains("copper")) return "COPPER";
        if (name.contains("gold")) return "GOLD";
        if (name.contains("zinc")) return "ZINC";
        if (name.contains("tin") || name.contains("sn")) return "SN";
        if (name.contains("aluminium") || name.contains("aluminum")) return "ALUMINIUM";

        for (String key : headers.keySet()) {
            if (key.contains("silver")) return "SILVER";
            if (key.contains("copper")) return "COPPER";
            if (key.contains("gold")) return "GOLD";
            if (key.contains("zinc")) return "ZINC";
            if (key.contains("tin") || key.contains("sn weight")) return "SN";
            if (key.contains("aluminium") || key.contains("aluminum") || key.contains("al weight")) {
                return "ALUMINIUM";
            }
        }

        return "UNKNOWN";
    }

    private Sheet findSupplierSheet(Workbook workbook) {
        if (workbook == null || workbook.getNumberOfSheets() == 0) return null;

        for (int i = 0; i < workbook.getNumberOfSheets(); i++) {
            Sheet sheet = workbook.getSheetAt(i);
            if (normalize(sheet.getSheetName()).contains("supplier")) {
                return sheet;
            }
        }

        return workbook.getSheetAt(0);
    }

    private boolean isRowEmpty(Row row, DataFormatter formatter) {
        if (row == null) return true;

        short last = row.getLastCellNum();
        if (last <= 0) return true;

        for (int i = 0; i < last; i++) {
            String value = getRawCell(row, i, formatter);
            if (!isBlank(value)) return false;
        }

        return true;
    }

    private String normalizeMetalName(String metal) {
        if (metal == null) return null;

        String value = metal.trim().toUpperCase(Locale.ROOT);
        if ("TIN".equals(value)) return "SN";
        if ("AL".equals(value) || "ALUMINUM".equals(value)) return "ALUMINIUM";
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

    private String firstNonBlank(String... values) {
        if (values == null) return null;

        for (String v : values) {
            if (v != null && !v.trim().isEmpty()) {
                return v.trim();
            }
        }

        return null;
    }

    private String trimToNull(String value) {
        return isBlank(value) ? null : value.trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private void validateExcelFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new RuntimeException("Excel file is empty");
        }

        String name = file.getOriginalFilename();
        if (name == null || (!name.toLowerCase().endsWith(".xlsx") && !name.toLowerCase().endsWith(".xls"))) {
            throw new RuntimeException("Only Excel files are allowed");
        }
    }

    private static class HeaderCell {
        private final String name;
        private final int index;

        private HeaderCell(String name, int index) {
            this.name = name;
            this.index = index;
        }
    }
}