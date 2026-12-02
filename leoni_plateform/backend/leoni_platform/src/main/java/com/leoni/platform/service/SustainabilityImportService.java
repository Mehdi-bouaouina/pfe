package com.leoni.platform.service;

import com.leoni.platform.dto.SustainabilityImportResultDto;
import com.leoni.platform.entity.SupplierSustainability;
import com.leoni.platform.repository.SupplierSustainabilityRepository;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SustainabilityImportService {

    private final SupplierSustainabilityRepository repository;

    @Transactional
    public SustainabilityImportResultDto importExcel(
            MultipartFile file,
            Integer year,
            String periodLabel,
            String importType
    ) {
        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {

            if (isSupplierEvaluationWorkbook(workbook)) {
                return importSupplierEvaluationWorkbook(workbook, file, year, periodLabel, importType);
            }

            if (isCocExportWorkbook(workbook)) {
                return importCoCWorkbook(workbook, file, year, periodLabel, importType);
            }

            return importGenericSupplierWorkbook(workbook, file, year, periodLabel, importType);

        } catch (Exception e) {
            throw new RuntimeException("Error importing sustainability Excel: " + e.getMessage(), e);
        }
    }


    @Transactional
    public SustainabilityImportResultDto importCriteria1(
            MultipartFile file,
            Integer year,
            String periodLabel,
            String importType
    ) {
        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {

            Sheet sheet = workbook.getSheetAt(0);
            Row header = findHeaderRow(sheet);

            int supplierCol = -1;
            int assessmentCol = -1;
            int cocStatusCol = -1;
            int cocAcceptCol = -1;
            int categoryCol = -1;

            for (int i = 0; i < header.getLastCellNum(); i++) {
                String col = normalizeHeader(
                        getCellStringValue(header.getCell(i))
                );

                if (col.contains("organisation name")) {
                    supplierCol = i;
                }

                if (col.contains("sustainability score")) {
                    assessmentCol = i;
                }

                if (col.contains("leoni code of conduct")
                        && col.contains("status")) {
                    cocStatusCol = i;
                }

                if (col.contains("do you accept the code of conduct")) {
                    cocAcceptCol = i;
                }

                if (col.contains("location details")
                        && col.contains("categories")) {
                    categoryCol = i;
                }
            }

            if (supplierCol == -1) {
                supplierCol = 2;
            }

            if (assessmentCol == -1) {
                assessmentCol = 53;
            }

            if (cocStatusCol == -1) {
                cocStatusCol = 5;
            }

            if (cocAcceptCol == -1) {
                cocAcceptCol = 32;
            }

            Map<String, List<BigDecimal>> assessmentMap =
                    new LinkedHashMap<>();

            Map<String, List<BigDecimal>> complianceMap =
                    new LinkedHashMap<>();

            Map<String, String> displayNameMap =
                    new LinkedHashMap<>();

            for (
                    int r = header.getRowNum() + 1;
                    r <= sheet.getLastRowNum();
                    r++
            ) {
                Row row = sheet.getRow(r);

                if (row == null) {
                    continue;
                }

                String supplierName =
                        getCellStringValue(
                                row.getCell(supplierCol)
                        ).trim();

                if (supplierName.isBlank()) {
                    continue;
                }

                if (supplierName.equalsIgnoreCase("supplier")) {
                    continue;
                }

                if (supplierName.matches("\\d+")) {
                    continue;
                }

                /*
                 * Keep only rows categorized as Key Supplier.
                 */
                if (categoryCol >= 0) {
                    String category = normalizeHeader(
                            getCellStringValue(
                                    row.getCell(categoryCol)
                            )
                    );

                    if (!category.contains("key supplier")) {
                        continue;
                    }
                }

                String key =
                        normalizeSupplierName(supplierName);

                if (key.isBlank()) {
                    continue;
                }

                BigDecimal assessment =
                        getNumericCellValue(
                                row.getCell(assessmentCol)
                        );

                if (assessment == null) {
                    assessment = BigDecimal.ZERO;
                } else {
                    assessment =
                            normalizeScoreToPercentage(
                                    assessment
                            );
                }

                String cocStatus =
                        getCellStringValue(
                                row.getCell(cocStatusCol)
                        );

                String cocAccept =
                        getCellStringValue(
                                row.getCell(cocAcceptCol)
                        );

                BigDecimal compliance =
                        mapComplianceScore(
                                cocStatus,
                                cocAccept
                        );

                displayNameMap.putIfAbsent(
                        key,
                        supplierName
                );

                assessmentMap
                        .computeIfAbsent(
                                key,
                                k -> new ArrayList<>()
                        )
                        .add(assessment);

                complianceMap
                        .computeIfAbsent(
                                key,
                                k -> new ArrayList<>()
                        )
                        .add(compliance);
            }

            int imported = 0;
            int skipped = 0;

            Set<String> savedSuppliers =
                    new HashSet<>();

            for (String key : assessmentMap.keySet()) {

                String supplierName =
                        displayNameMap.get(key);

                BigDecimal avgAssessment =
                        averageList(
                                assessmentMap.get(key)
                        );

                BigDecimal avgCompliance =
                        averageList(
                                complianceMap.getOrDefault(
                                        key,
                                        List.of(BigDecimal.ZERO)
                                )
                        );

                /*
                 * Criteria 1 updates only suppliers already created
                 * by Criteria 3.1. It must not create new suppliers.
                 */
                SupplierSustainability entity =
                        findBestMatch(
                                year,
                                periodLabel,
                                supplierName
                        );

                if (entity == null) {
                    skipped++;
                    continue;
                }

                String savedKey =
                        normalizeSupplierName(
                                entity.getSupplierName()
                        );

                /*
                 * Avoid updating the same database supplier more than once
                 * when different Excel names match the same supplier.
                 */
                if (!savedSuppliers.add(savedKey)) {
                    continue;
                }

                entity.setAssessmentScore(
                        scale2(avgAssessment)
                );

                entity.setComplianceScore(
                        scale2(avgCompliance)
                );

                if (entity.getTransparencyScore() == null) {
                    entity.setTransparencyScore(
                            BigDecimal.ZERO
                    );
                }

                if (entity.getCooperationScore() == null) {
                    entity.setCooperationScore(
                            BigDecimal.ZERO
                    );
                }

                recalculateFinalScore(entity);

                entity.setSourceFileName(
                        file.getOriginalFilename()
                );

                entity.setImportType(importType);

                repository.save(entity);
                imported++;
            }

            return buildResult(
                    "Criteria 1 imported successfully"
                            + " - skipped unmatched suppliers: "
                            + skipped,
                    file,
                    year,
                    periodLabel,
                    importType,
                    imported
            );

        } catch (Exception e) {
            throw new RuntimeException(
                    "Error importing Criteria 1: "
                            + e.getMessage(),
                    e
            );
        }
    }

    @Transactional
    public SustainabilityImportResultDto importCriteria2(
            MultipartFile file,
            Integer year,
            String periodLabel,
            String importType
    ) {
        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {

            Sheet sheet = workbook.getSheetAt(0);

            Row header = null;
            for (int r = 0; r <= Math.min(sheet.getLastRowNum(), 30); r++) {
                Row row = sheet.getRow(r);
                if (row == null) continue;

                for (int c = 0; c < row.getLastCellNum(); c++) {
                    String value = normalizeHeader(getCellStringValue(row.getCell(c)));
                    if (value.contains("supplier name")) {
                        header = row;
                        break;
                    }
                }

                if (header != null) break;
            }

            if (header == null) {
                throw new RuntimeException("Criteria 2 header row not found");
            }

            int supplierCol = -1;
            int automaticStatusCol = -1;

            for (int i = 0; i < header.getLastCellNum(); i++) {
                String col = normalizeHeader(getCellStringValue(header.getCell(i)));

                if (col.contains("supplier name")) supplierCol = i;
                if (col.contains("automatic status")) automaticStatusCol = i;
            }

            if (supplierCol == -1) supplierCol = 2;
            if (automaticStatusCol == -1) automaticStatusCol = 12;

            int updated = 0;
            int skipped = 0;

            for (int r = header.getRowNum() + 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null) continue;

                String supplierName = getCellStringValue(row.getCell(supplierCol)).trim();
                if (supplierName.isBlank()) continue;

                String status = getCellStringValue(row.getCell(automaticStatusCol)).trim();

                BigDecimal compliance;
                if (status.equalsIgnoreCase("Accepted")) {
                    compliance = BigDecimal.valueOf(100);
                } else if (status.equalsIgnoreCase("Own COC")) {
                    compliance = BigDecimal.valueOf(80);
                } else {
                    compliance = BigDecimal.ZERO;
                }

                SupplierSustainability entity = findBestMatch(year, periodLabel, supplierName);

                if (entity == null) {
                    skipped++;
                    continue;
                }

                entity.setComplianceScore(scale2(compliance));
                recalculateFinalScore(entity);

                entity.setSourceFileName(file.getOriginalFilename());
                entity.setImportType(importType);

                repository.save(entity);
                updated++;
            }

            return buildResult(
                    "Criteria 2 imported successfully - skipped unmatched suppliers: " + skipped,
                    file,
                    year,
                    periodLabel,
                    importType,
                    updated
            );

        } catch (Exception e) {
            throw new RuntimeException("Error importing Criteria 2: " + e.getMessage(), e);
        }
    }
    @Transactional
    public SustainabilityImportResultDto importCriteria31(
            MultipartFile file,
            Integer year,
            String periodLabel,
            String importType
    ) {
        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {

            Sheet sheet = workbook.getSheetAt(0);
            FormulaEvaluator evaluator =
                    workbook.getCreationHelper().createFormulaEvaluator();

            Row header = null;

            for (int r = 0; r <= Math.min(sheet.getLastRowNum(), 40); r++) {
                Row row = sheet.getRow(r);
                if (row == null) continue;

                boolean hasSupplier = false;
                boolean hasRecycled = false;
                boolean hasReactivity = false;
                boolean hasPfas = false;

                for (int c = 0; c < row.getLastCellNum(); c++) {
                    String value =
                            normalizeHeader(getCellStringValue(row.getCell(c)));

                    if (value.startsWith("supplier")) {
                        hasSupplier = true;
                    }

                    if (value.contains("recycled content")) {
                        hasRecycled = true;
                    }

                    if (value.contains("reactivity")) {
                        hasReactivity = true;
                    }

                    if (value.contains("pfas")) {
                        hasPfas = true;
                    }
                }

                if (hasSupplier && hasRecycled && hasReactivity && hasPfas) {
                    header = row;
                    break;
                }
            }

            if (header == null) {
                throw new RuntimeException(
                        "Criteria 3.1 real header row not found"
                );
            }

            int supplierCol = -1;
            int recycledCol = -1;
            int reactivityCol = -1;
            int pfasCol = -1;
            int cmrtCol = -1;

            for (int i = 0; i < header.getLastCellNum(); i++) {
                String col =
                        normalizeHeader(getCellStringValue(header.getCell(i)));

                if (col.startsWith("supplier")) {
                    supplierCol = i;
                }

                if (col.contains("recycled content")) {
                    recycledCol = i;
                }

                if (col.contains("reactivity")) {
                    reactivityCol = i;
                }

                if (col.contains("pfas")) {
                    pfasCol = i;
                }

                if (
                        (col.contains("rating")
                                || col.contains("check automatisation"))
                                && i > pfasCol
                ) {
                    cmrtCol = i;
                }
            }

            if (supplierCol == -1) {
                throw new RuntimeException(
                        "Supplier column not found in Criteria 3.1"
                );
            }

            if (recycledCol == -1) {
                throw new RuntimeException(
                        "Recycled content column not found in Criteria 3.1"
                );
            }

            if (reactivityCol == -1) {
                throw new RuntimeException(
                        "Reactivity column not found in Criteria 3.1"
                );
            }

            if (pfasCol == -1) {
                throw new RuntimeException(
                        "PFAS column not found in Criteria 3.1"
                );
            }

            if (cmrtCol == -1) {
                cmrtCol = 13;
            }

            int updated = 0;

            Set<String> processedSuppliers = new HashSet<>();
            Set<String> keySupplierScope = new HashSet<>();

            for (
                    int r = header.getRowNum() + 1;
                    r <= sheet.getLastRowNum();
                    r++
            ) {
                Row row = sheet.getRow(r);
                if (row == null) continue;

                String supplierName =
                        getCellStringValue(row.getCell(supplierCol)).trim();

                if (supplierName.isBlank()) continue;
                if (supplierName.equalsIgnoreCase("supplier")) continue;
                if (supplierName.matches("\\d+")) continue;
                if (supplierName.equalsIgnoreCase("NA")) continue;

                String key = normalizeSupplierName(supplierName);

                if (key.isBlank()) {
                    continue;
                }

                if (!processedSuppliers.add(key)) {
                    continue;
                }

                // Criteria 3.1 represents the official Key Supplier scope
                keySupplierScope.add(key);

                SupplierSustainability entity =
                        findExactOrCreateSupplier(
                                supplierName,
                                year,
                                periodLabel
                        );

                BigDecimal recycled =
                        readCriteriaNumber(
                                row.getCell(recycledCol),
                                evaluator
                        );

                BigDecimal reactivity =
                        readCriteriaNumber(
                                row.getCell(reactivityCol),
                                evaluator
                        );

                BigDecimal pfas =
                        readCriteriaNumber(
                                row.getCell(pfasCol),
                                evaluator
                        );

                BigDecimal cmrt =
                        readCriteriaNumber(
                                row.getCell(cmrtCol),
                                evaluator
                        );

                BigDecimal imdsScore =
                        averageNonNull(
                                recycled,
                                reactivity,
                                pfas
                        );

                BigDecimal transparencyScore = imdsScore
                        .multiply(BigDecimal.valueOf(0.70))
                        .add(
                                cmrt.multiply(
                                        BigDecimal.valueOf(0.10)
                                )
                        )
                        .setScale(2, RoundingMode.HALF_UP);

                entity.setTransparencyScore(
                        scale2(
                                transparencyScore.multiply(
                                        BigDecimal.TEN
                                )
                        )
                );

                recalculateFinalScore(entity);

                entity.setSourceFileName(file.getOriginalFilename());
                entity.setImportType(importType);

                repository.save(entity);
                updated++;
            }

            /*
             * Flush the 39 Key Suppliers before reading the complete
             * supplier list for the selected year and period.
             */
            repository.flush();

            List<SupplierSustainability> periodSuppliers =
                    repository.findByYearAndPeriodLabelOrderBySupplierNameAsc(
                            year,
                            periodLabel
                    );

            List<SupplierSustainability> suppliersOutsideScope =
                    periodSuppliers.stream()
                            .filter(
                                    supplier ->
                                            !keySupplierScope.contains(
                                                    normalizeSupplierName(
                                                            supplier.getSupplierName()
                                                    )
                                            )
                            )
                            .toList();

            int deleted = suppliersOutsideScope.size();

            if (!suppliersOutsideScope.isEmpty()) {
                repository.deleteAllInBatch(suppliersOutsideScope);
                repository.flush();
            }

            return buildResult(
                    "Criteria 3.1 imported successfully"
                            + " - scope: " + keySupplierScope.size()
                            + " - deleted outside scope: " + deleted,
                    file,
                    year,
                    periodLabel,
                    importType,
                    updated
            );

        } catch (Exception e) {
            throw new RuntimeException(
                    "Error importing Criteria 3.1: " + e.getMessage(),
                    e
            );
        }
    }
    @Transactional
    public SustainabilityImportResultDto importCriteria32(
            MultipartFile file,
            Integer year,
            String periodLabel,
            String importType
    ) {
        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {

            Sheet sheet = workbook.getSheetAt(0);

            Row header = null;

            for (int r = 0; r <= Math.min(sheet.getLastRowNum(), 30); r++) {
                Row row = sheet.getRow(r);
                if (row == null) continue;

                boolean hasSupplier = false;
                boolean hasStatus = false;

                for (int c = 0; c < row.getLastCellNum(); c++) {
                    String value = normalizeHeader(getCellStringValue(row.getCell(c)));

                    if (value.contains("supplier group name")) {
                        hasSupplier = true;
                    }

                    if (value.contains("status correct")) {
                        hasStatus = true;
                    }
                }

                if (hasSupplier && hasStatus) {
                    header = row;
                    break;
                }
            }

            if (header == null) {
                throw new RuntimeException("Criteria 3.2 header row not found");
            }

            int supplierCol = -1;
            int statusCol = -1;

            for (int i = 0; i < header.getLastCellNum(); i++) {
                String col = normalizeHeader(getCellStringValue(header.getCell(i)));

                if (col.contains("supplier group name")) {
                    supplierCol = i;
                }

                if (col.contains("status correct")) {
                    statusCol = i;
                }
            }

            if (supplierCol == -1) {
                throw new RuntimeException("Supplier group name column not found");
            }

            if (statusCol == -1) {
                throw new RuntimeException("Status correct column not found");
            }

            int updated = 0;
            int skipped = 0;

            Set<String> processedSuppliers = new HashSet<>();

            for (int r = header.getRowNum() + 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null) continue;

                String supplierName =
                        getCellStringValue(row.getCell(supplierCol)).trim();

                if (supplierName.isBlank()) continue;
                if (supplierName.matches("\\d+")) continue;
                if (supplierName.equalsIgnoreCase("supplier")) continue;
                if (supplierName.equalsIgnoreCase("NA")) continue;

                String key = normalizeSupplierName(supplierName);

                if (key.isBlank()) {
                    continue;
                }

                if (!processedSuppliers.add(key)) {
                    continue;
                }

                SupplierSustainability entity =
                        findBestMatch(year, periodLabel, supplierName);

                if (entity == null) {
                    skipped++;
                    continue;
                }

                String status =
                        getCellStringValue(row.getCell(statusCol)).trim();

                BigDecimal pcfScore = mapPcfScore(status);

                BigDecimal oldTransparency =
                        entity.getTransparencyScore() == null
                                ? BigDecimal.ZERO
                                : entity.getTransparencyScore();

                BigDecimal pcfContribution = pcfScore
                        .multiply(BigDecimal.valueOf(0.20))
                        .multiply(BigDecimal.TEN);

                BigDecimal newTransparency = oldTransparency
                        .add(pcfContribution)
                        .setScale(2, RoundingMode.HALF_UP);

                entity.setTransparencyScore(newTransparency);

                recalculateFinalScore(entity);

                entity.setSourceFileName(file.getOriginalFilename());
                entity.setImportType(importType);

                repository.save(entity);
                updated++;
            }

            return buildResult(
                    "Criteria 3.2 imported successfully - skipped unmatched suppliers: "
                            + skipped,
                    file,
                    year,
                    periodLabel,
                    importType,
                    updated
            );

        } catch (Exception e) {
            throw new RuntimeException(
                    "Error importing Criteria 3.2: " + e.getMessage(),
                    e
            );
        }
    }

    @Transactional
    public SustainabilityImportResultDto importCriteria4(
            MultipartFile file,
            Integer year,
            String periodLabel,
            String importType
    ) {
        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {

            Sheet sheet = workbook.getSheetAt(0);
            FormulaEvaluator evaluator = workbook.getCreationHelper().createFormulaEvaluator();

            Row header = null;

            for (int r = 0; r <= Math.min(sheet.getLastRowNum(), 30); r++) {
                Row row = sheet.getRow(r);
                if (row == null) continue;

                boolean hasSupplier = false;
                boolean hasGhg = false;
                boolean hasRenewable = false;
                boolean hasPro = false;

                for (int c = 0; c < row.getLastCellNum(); c++) {
                    String value = normalizeHeader(getCellStringValue(row.getCell(c)));

                    if (value.contains("supplier")) hasSupplier = true;
                    if (value.contains("ghg") && value.contains("reduction")) hasGhg = true;
                    if (value.contains("renewable") && value.contains("energy")) hasRenewable = true;
                    if (value.contains("pro") && value.contains("cooperation")) hasPro = true;
                }

                if (hasSupplier && hasGhg && hasRenewable && hasPro) {
                    header = row;
                    break;
                }
            }

            if (header == null) {
                throw new RuntimeException("Criteria 4 header row not found");
            }

            int supplierCol = -1;
            int ghgCol = -1;
            int renewableCol = -1;
            int sbtiCol = -1;
            int cdpCol = -1;
            int csrCol = -1;
            int proCol = -1;

            for (int i = 0; i < header.getLastCellNum(); i++) {
                String col = normalizeHeader(getCellStringValue(header.getCell(i)));

                if (col.contains("supplier")) supplierCol = i;
                if (col.contains("ghg") && col.contains("reduction")) ghgCol = i;
                if (col.contains("renewable") && col.contains("energy")) renewableCol = i;
                if (col.contains("sbti")) sbtiCol = i;
                if (col.contains("cdp")) cdpCol = i;
                if (col.contains("csr") && col.contains("supply chain")) csrCol = i;

                if ((col.contains("pro") && col.contains("cooperation"))
                        && !col.contains("last year")) {
                    proCol = i;
                }
            }

            if (supplierCol == -1) throw new RuntimeException("Supplier column not found in Criteria 4");
            if (ghgCol == -1) throw new RuntimeException("GHG reduction targets column not found in Criteria 4");
            if (renewableCol == -1) throw new RuntimeException("Renewable energy column not found in Criteria 4");
            if (sbtiCol == -1) throw new RuntimeException("SBTI verification column not found in Criteria 4");
            if (cdpCol == -1) throw new RuntimeException("CDP scoring column not found in Criteria 4");
            if (csrCol == -1) throw new RuntimeException("CSR requirement to supply chain column not found in Criteria 4");
            if (proCol == -1) throw new RuntimeException("Pro-activness & Cooperation column not found in Criteria 4");

            int updated = 0;
            int skipped = 0;

            Set<String> processedSuppliers = new HashSet<>();

            for (int r = header.getRowNum() + 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null) continue;

                String supplierName = getCellStringValue(row.getCell(supplierCol)).trim();

                if (supplierName.isBlank()) continue;
                if (supplierName.matches("\\d+")) continue;
                if (supplierName.equalsIgnoreCase("supplier")) continue;
                if (supplierName.equalsIgnoreCase("NA")) continue;

                String key = normalizeSupplierName(supplierName);
                if (key.isBlank()) continue;

                if (!processedSuppliers.add(key)) {
                    continue;
                }

                SupplierSustainability entity = findBestMatch(year, periodLabel, supplierName);

                if (entity == null) {
                    skipped++;
                    continue;
                }

                BigDecimal ghg = readCriteriaNumberCached(row.getCell(ghgCol), evaluator);
                BigDecimal renewable = readCriteriaNumberCached(row.getCell(renewableCol), evaluator);
                BigDecimal sbti = readCriteriaNumberCached(row.getCell(sbtiCol), evaluator);
                BigDecimal cdp = readCriteriaNumberCached(row.getCell(cdpCol), evaluator);
                BigDecimal csr = readCriteriaNumberCached(row.getCell(csrCol), evaluator);
                BigDecimal pro = readCriteriaNumberCached(row.getCell(proCol), evaluator);

                BigDecimal cooperationScore = ghg.multiply(BigDecimal.valueOf(0.25))
                        .add(renewable.multiply(BigDecimal.valueOf(0.25)))
                        .add(sbti.multiply(BigDecimal.valueOf(0.10)))
                        .add(cdp.multiply(BigDecimal.valueOf(0.05)))
                        .add(csr.multiply(BigDecimal.valueOf(0.10)))
                        .add(pro.multiply(BigDecimal.valueOf(0.25)))
                        .setScale(2, RoundingMode.HALF_UP);

                entity.setCooperationScore(scale2(cooperationScore.multiply(BigDecimal.TEN)));
                recalculateFinalScore(entity);

                entity.setSourceFileName(file.getOriginalFilename());
                entity.setImportType(importType);

                repository.save(entity);
                updated++;
            }

            return buildResult(
                    "Criteria 4 imported successfully - skipped unmatched suppliers: " + skipped,
                    file,
                    year,
                    periodLabel,
                    importType,
                    updated
            );

        } catch (Exception e) {
            throw new RuntimeException("Error importing Criteria 4: " + e.getMessage(), e);
        }
    }

    private SustainabilityImportResultDto importSupplierEvaluationWorkbook(
            Workbook workbook,
            MultipartFile file,
            Integer year,
            String periodLabel,
            String importType
    ) {
        Sheet saqSheet = workbook.getSheet("Criteria 1 SAQ");
        Sheet cocYesSheet = workbook.getSheet("Criteria 2  COC Yes");
        Sheet cocYesButSheet = workbook.getSheet("Criteria 2  COC Yes but");

        if (saqSheet == null) throw new RuntimeException("Sheet 'Criteria 1 SAQ' not found");
        if (cocYesSheet == null) throw new RuntimeException("Sheet 'Criteria 2  COC Yes' not found");
        if (cocYesButSheet == null) throw new RuntimeException("Sheet 'Criteria 2  COC Yes but' not found");

        Map<String, BigDecimal> assessmentMap = extractAssessmentScores(saqSheet);
        Set<String> cocYes = extractSuppliers(cocYesSheet);
        Set<String> cocYesBut = extractSuppliers(cocYesButSheet);

        int count = 0;

        for (Map.Entry<String, BigDecimal> entry : assessmentMap.entrySet()) {
            String supplier = entry.getKey();
            BigDecimal assessment = scale2(entry.getValue());

            BigDecimal compliance = BigDecimal.ZERO;
            String normalizedSupplier = normalizeSupplierName(supplier);

            if (containsNormalizedSupplier(cocYes, normalizedSupplier)) {
                compliance = BigDecimal.valueOf(100);
            } else if (containsNormalizedSupplier(cocYesBut, normalizedSupplier)) {
                compliance = BigDecimal.valueOf(80);
            }

            SupplierSustainability entity = findOrCreateSupplier(supplier, year, periodLabel);

            entity.setAssessmentScore(scale2(assessment));
            entity.setComplianceScore(scale2(compliance));

            if (entity.getTransparencyScore() == null) {
                entity.setTransparencyScore(BigDecimal.ZERO);
            }

            if (entity.getCooperationScore() == null) {
                entity.setCooperationScore(BigDecimal.ZERO);
            }

            recalculateFinalScore(entity);

            entity.setSourceFileName(file.getOriginalFilename());
            entity.setImportType(importType);

            repository.save(entity);
            count++;
        }

        return buildResult("Supplier Evaluation Excel imported successfully", file, year, periodLabel, importType, count);
    }

    private SustainabilityImportResultDto importCoCWorkbook(
            Workbook workbook,
            MultipartFile file,
            Integer year,
            String periodLabel,
            String importType
    ) {
        Sheet sheet = workbook.getSheetAt(0);
        if (sheet == null) throw new RuntimeException("Sheet not found");

        Row header = findHeaderRow(sheet);
        if (header == null) throw new RuntimeException("Header row not found");

        int supplierCol = -1;
        int statusCol = -1;
        int acceptCol = -1;

        for (int i = 0; i < header.getLastCellNum(); i++) {
            String colName = normalizeHeader(getCellStringValue(header.getCell(i)));

            if (colName.contains("organisation name") || colName.contains("supplier")) {
                supplierCol = i;
            }

            if (colName.contains("code of conduct")
                    && colName.contains("questionnaire properties")
                    && colName.contains("status")) {
                statusCol = i;
            }

            if (colName.contains("do you accept the code of conduct")) {
                acceptCol = i;
            }
        }

        if (supplierCol == -1) throw new RuntimeException("Supplier column not found");
        if (statusCol == -1 && acceptCol == -1) {
            throw new RuntimeException("Neither Status column nor Acceptance column was found");
        }

        int updatedCount = 0;
        int skippedCount = 0;

        for (int i = header.getRowNum() + 1; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row == null) continue;

            String supplierName = getCellStringValue(row.getCell(supplierCol)).trim();
            if (supplierName.isBlank()) continue;

            SupplierSustainability entity = findBestMatch(year, periodLabel, supplierName);

            if (entity == null) {
                skippedCount++;
                continue;
            }

            String status = statusCol >= 0 ? getCellStringValue(row.getCell(statusCol)) : "";
            String accept = acceptCol >= 0 ? getCellStringValue(row.getCell(acceptCol)) : "";

            BigDecimal complianceScore = mapComplianceScore(status, accept);

            entity.setComplianceScore(scale2(complianceScore));

            if (entity.getAssessmentScore() == null) {
                entity.setAssessmentScore(BigDecimal.ZERO);
            }

            if (entity.getTransparencyScore() == null) {
                entity.setTransparencyScore(BigDecimal.ZERO);
            }

            if (entity.getCooperationScore() == null) {
                entity.setCooperationScore(BigDecimal.ZERO);
            }

            recalculateFinalScore(entity);

            entity.setSourceFileName(file.getOriginalFilename());
            entity.setImportType(importType);

            repository.save(entity);
            updatedCount++;
        }

        return buildResult(
                "CoC export Excel imported successfully - skipped unmatched suppliers: " + skippedCount,
                file,
                year,
                periodLabel,
                importType,
                updatedCount
        );
    }

    private SustainabilityImportResultDto importGenericSupplierWorkbook(
            Workbook workbook,
            MultipartFile file,
            Integer year,
            String periodLabel,
            String importType
    ) {
        Sheet sheet = workbook.getSheetAt(0);
        if (sheet == null) throw new RuntimeException("Sheet not found");

        Row header = findHeaderRow(sheet);
        if (header == null) throw new RuntimeException("Header row not found in generic supplier file");

        int supplierCol = -1;
        int assessmentCol = -1;
        int complianceCol = -1;
        int transparencyCol = -1;
        int cooperationCol = -1;

        for (int i = 0; i < header.getLastCellNum(); i++) {
            String col = normalizeHeader(getCellStringValue(header.getCell(i)));

            if (supplierCol == -1 && (
                    col.contains("supplier")
                            || col.contains("organisation name")
                            || col.contains("organization name")
                            || col.contains("vendor")
                            || col.contains("name")
            )) {
                supplierCol = i;
            }

            if (assessmentCol == -1 && (
                    col.contains("assessment")
                            || col.contains("sustainability score")
                            || col.equals("score")
                            || col.contains("rating")
            )) {
                assessmentCol = i;
            }

            if (complianceCol == -1 && (
                    col.contains("compliance")
                            || col.contains("coc")
                            || col.contains("code of conduct")
            )) {
                complianceCol = i;
            }

            if (transparencyCol == -1 && (
                    col.contains("transparency")
                            || col.contains("imds")
                            || col.contains("cmrt")
                            || col.contains("emrt")
                            || col.contains("pcf")
            )) {
                transparencyCol = i;
            }

            if (cooperationCol == -1 && (
                    col.contains("cooperation")
                            || col.contains("cooperation score")
            )) {
                cooperationCol = i;
            }
        }

        if (supplierCol == -1) supplierCol = 0;

        int updated = 0;
        int skipped = 0;

        for (int i = header.getRowNum() + 1; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row == null) continue;

            String supplierName = getCellStringValue(row.getCell(supplierCol)).trim();

            if (supplierName.isBlank()) continue;
            if (supplierName.equalsIgnoreCase("grand total")) continue;

            SupplierSustainability entity = findBestMatch(year, periodLabel, supplierName);

            if (entity == null) {
                skipped++;
                continue;
            }

            BigDecimal assessment = assessmentCol >= 0 ? getNumericCellValue(row.getCell(assessmentCol)) : null;
            BigDecimal compliance = complianceCol >= 0 ? getNumericCellValue(row.getCell(complianceCol)) : null;
            BigDecimal transparency = transparencyCol >= 0 ? getNumericCellValue(row.getCell(transparencyCol)) : null;
            BigDecimal cooperation = cooperationCol >= 0 ? getNumericCellValue(row.getCell(cooperationCol)) : null;

            if (assessment != null) entity.setAssessmentScore(scale2(normalizeScoreToPercentage(assessment)));
            if (compliance != null) entity.setComplianceScore(scale2(normalizeScoreToPercentage(compliance)));
            if (transparency != null) entity.setTransparencyScore(scale2(normalizeScoreToPercentage(transparency)));
            if (cooperation != null) entity.setCooperationScore(scale2(normalizeScoreToPercentage(cooperation)));

            if (entity.getAssessmentScore() == null) entity.setAssessmentScore(BigDecimal.ZERO);
            if (entity.getComplianceScore() == null) entity.setComplianceScore(BigDecimal.ZERO);
            if (entity.getTransparencyScore() == null) entity.setTransparencyScore(BigDecimal.ZERO);
            if (entity.getCooperationScore() == null) entity.setCooperationScore(BigDecimal.ZERO);

            recalculateFinalScore(entity);

            entity.setSourceFileName(file.getOriginalFilename());
            entity.setImportType(importType);



            repository.save(entity);
            updated++;
        }

        if (updated == 0) {
            throw new RuntimeException("Unsupported file structure or no matched suppliers found. Skipped: " + skipped);
        }

        return buildResult(
                "Generic sustainability supplier file updated successfully - skipped unmatched suppliers: " + skipped,
                file,
                year,
                periodLabel,
                importType,
                updated
        );
    }

    private SupplierSustainability findOrCreateSupplier(String supplierName, Integer year, String periodLabel) {
        SupplierSustainability exact = repository
                .findFirstByYearAndPeriodLabelAndSupplierNameIgnoreCase(year, periodLabel, supplierName.trim())
                .orElse(null);

        if (exact != null) {
            return exact;
        }

        SupplierSustainability matched = findBestMatch(year, periodLabel, supplierName);
        if (matched != null) {
            return matched;
        }

        return SupplierSustainability.builder()
                .supplierName(supplierName.trim())
                .year(year)
                .periodLabel(periodLabel)
                .assessmentScore(BigDecimal.ZERO)
                .complianceScore(BigDecimal.ZERO)
                .transparencyScore(BigDecimal.ZERO)
                .cooperationScore(BigDecimal.ZERO)
                .finalScore(BigDecimal.ZERO)
                .sustainabilityLevel("LOW")
                .aiRecommendation("Risky supplier for sustainability")
                .build();
    }

    private SupplierSustainability findBestMatch(
            Integer year,
            String periodLabel,
            String supplierName
    ) {
        String normalized = normalizeSupplierName(supplierName);

        if (normalized.isBlank()) {
            return null;
        }

        List<SupplierSustainability> suppliers =
                repository.findByYearAndPeriodLabelOrderBySupplierNameAsc(
                        year,
                        periodLabel
                );

        // Exact normalized match first
        for (SupplierSustainability supplier : suppliers) {
            String dbName =
                    normalizeSupplierName(supplier.getSupplierName());

            if (dbName.equals(normalized)) {
                return supplier;
            }
        }

        SupplierSustainability best = null;
        int bestScore = 0;

        for (SupplierSustainability supplier : suppliers) {
            String dbName =
                    normalizeSupplierName(supplier.getSupplierName());

            if (!shareImportantToken(dbName, normalized)) {
                continue;
            }

            int score = matchScore(dbName, normalized);

            if (score > bestScore) {
                bestScore = score;
                best = supplier;
            }
        }

        return bestScore >= 60 ? best : null;
    }

    private int matchScore(String dbName, String inputName) {

        if (dbName.equals(inputName)) {
            return 100;
        }

        if ((dbName.contains(inputName) || inputName.contains(dbName))
                && Math.min(dbName.length(), inputName.length()) >= 5) {
            return 90;
        }

        String[] dbTokens = dbName.split(" ");
        String[] inputTokens = inputName.split(" ");

        int score = 0;

        for (String inputToken : inputTokens) {
            if (inputToken.length() < 3) continue;

            for (String dbToken : dbTokens) {
                if (dbToken.length() < 3) continue;

                if (dbToken.equals(inputToken)) {
                    score += 30;
                    break;
                }

                if (dbToken.contains(inputToken)
                        || inputToken.contains(dbToken)) {
                    score += 20;
                    break;
                }

                if (dbToken.startsWith(inputToken)
                        || inputToken.startsWith(dbToken)) {
                    score += 15;
                    break;
                }
            }
        }

        return score;
    }

    private boolean shareImportantToken(String a, String b) {
        Set<String> stopWords = Set.of(
                "the", "and", "international", "industrial", "electronic", "electronics",
                "automotive", "technology", "technologies", "system", "systems"
        );

        Set<String> tokensA = Arrays.stream(a.split(" "))
                .filter(token -> !token.isBlank())
                .filter(token -> token.length() > 3)
                .filter(token -> !stopWords.contains(token))
                .collect(Collectors.toSet());

        Set<String> tokensB = Arrays.stream(b.split(" "))
                .filter(token -> !token.isBlank())
                .filter(token -> token.length() > 3)
                .filter(token -> !stopWords.contains(token))
                .collect(Collectors.toSet());

        for (String token : tokensA) {
            if (tokensB.contains(token)) return true;
        }

        return false;
    }

    private SustainabilityImportResultDto buildResult(
            String message,
            MultipartFile file,
            Integer year,
            String periodLabel,
            String importType,
            int count
    ) {
        return SustainabilityImportResultDto.builder()
                .message(message)
                .fileName(file.getOriginalFilename())
                .year(year)
                .periodLabel(periodLabel)
                .importType(importType)
                .importedSuppliers(count)
                .build();
    }

    private void recalculateFinalScore(SupplierSustainability entity) {
        if (entity.getAssessmentScore() == null) entity.setAssessmentScore(BigDecimal.ZERO);
        if (entity.getComplianceScore() == null) entity.setComplianceScore(BigDecimal.ZERO);
        if (entity.getTransparencyScore() == null) entity.setTransparencyScore(BigDecimal.ZERO);
        if (entity.getCooperationScore() == null) entity.setCooperationScore(BigDecimal.ZERO);

        BigDecimal finalScore = calculateFinalScore(
                entity.getAssessmentScore(),
                entity.getComplianceScore(),
                entity.getTransparencyScore(),
                entity.getCooperationScore()
        );

        entity.setFinalScore(scale2(finalScore));
        entity.setSustainabilityLevel(calculateLevel(finalScore));
        entity.setAiRecommendation(getRecommendation(finalScore));
        entity.setAssessmentEvaluation(calculateEvaluation(entity.getAssessmentScore()));
        entity.setComplianceEvaluation(calculateEvaluation(entity.getComplianceScore()));
        entity.setTransparencyEvaluation(calculateEvaluation(entity.getTransparencyScore()));
        entity.setCooperationEvaluation(calculateEvaluation(entity.getCooperationScore()));
    }

    private BigDecimal calculateFinalScore(
            BigDecimal assessment,
            BigDecimal compliance,
            BigDecimal transparency,
            BigDecimal cooperation
    ) {
        if (assessment == null) assessment = BigDecimal.ZERO;
        if (compliance == null) compliance = BigDecimal.ZERO;
        if (transparency == null) transparency = BigDecimal.ZERO;
        if (cooperation == null) cooperation = BigDecimal.ZERO;

        return assessment.multiply(BigDecimal.valueOf(0.50))
                .add(compliance.multiply(BigDecimal.valueOf(0.20)))
                .add(transparency.multiply(BigDecimal.valueOf(0.20)))
                .add(cooperation.multiply(BigDecimal.valueOf(0.10)))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private String calculateLevel(BigDecimal score) {
        if (score == null) return "LOW";
        if (score.compareTo(BigDecimal.valueOf(30)) < 0) return "LOW";
        if (score.compareTo(BigDecimal.valueOf(80)) < 0) return "MEDIUM";
        return "HIGH";
    }

    private String getRecommendation(BigDecimal score) {
        if (score == null) return "Risky supplier for sustainability";
        if (score.compareTo(BigDecimal.valueOf(30)) < 0) return "Risky supplier for sustainability";
        if (score.compareTo(BigDecimal.valueOf(80)) < 0) return "Needs sustainability improvement";
        return "Recommended sustainable supplier";
    }

    private Map<String, BigDecimal> extractAssessmentScores(Sheet sheet) {
        Map<String, List<BigDecimal>> tempMap = new LinkedHashMap<>();

        Row header = findHeaderRow(sheet);
        if (header == null) throw new RuntimeException("Header row not found in SAQ sheet");

        int supplierCol = -1;
        int scoreCol = -1;

        for (int i = 0; i < header.getLastCellNum(); i++) {
            String colName = normalizeHeader(getCellStringValue(header.getCell(i)));

            if (colName.contains("etiquettes de lignes") || colName.contains("supplier")) {
                supplierCol = i;
            }

            if (colName.contains("sustainability score") || colName.contains("score")) {
                scoreCol = i;
            }
        }

        if (supplierCol == -1) supplierCol = 0;
        if (scoreCol == -1) scoreCol = 1;

        for (int i = header.getRowNum() + 1; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row == null) continue;

            String supplier = getCellStringValue(row.getCell(supplierCol)).trim();
            if (supplier.isEmpty()) continue;
            if (supplier.equalsIgnoreCase("grand total")) continue;

            BigDecimal value = getNumericCellValue(row.getCell(scoreCol));
            if (value == null) continue;

            value = normalizeScoreToPercentage(value);
            tempMap.computeIfAbsent(supplier, k -> new ArrayList<>()).add(value);
        }

        return tempMap.entrySet().stream().collect(Collectors.toMap(
                Map.Entry::getKey,
                entry -> entry.getValue()
                        .stream()
                        .reduce(BigDecimal.ZERO, BigDecimal::add)
                        .divide(BigDecimal.valueOf(entry.getValue().size()), 2, RoundingMode.HALF_UP),
                (a, b) -> a,
                LinkedHashMap::new
        ));
    }

    private BigDecimal normalizeScoreToPercentage(BigDecimal value) {
        if (value == null) return BigDecimal.ZERO;
        if (value.compareTo(BigDecimal.ONE) <= 0) return value.multiply(BigDecimal.valueOf(100));
        if (value.compareTo(BigDecimal.TEN) <= 0) return value.multiply(BigDecimal.TEN);
        return value;
    }

    private BigDecimal mapComplianceScore(String status, String accept) {
        String normalizedStatus = status == null ? "" : status.trim().toLowerCase();
        String normalizedAccept = accept == null ? "" : accept.trim().toLowerCase();

        if (normalizedAccept.contains("yes, with exceptions") || normalizedAccept.contains("yes with exceptions")) {
            return BigDecimal.valueOf(80);
        }

        if (normalizedAccept.equals("yes") || normalizedAccept.contains("accepted")) {
            return BigDecimal.valueOf(100);
        }

        if (normalizedAccept.equals("no")) {
            return BigDecimal.ZERO;
        }

        if (normalizedStatus.contains("in progress")
                || normalizedStatus.contains("progress")
                || normalizedStatus.contains("responding")
                || normalizedStatus.contains("partial")) {
            return BigDecimal.valueOf(80);
        }

        return BigDecimal.ZERO;
    }

    private boolean isSupplierEvaluationWorkbook(Workbook workbook) {
        return workbook.getSheet("Criteria 1 SAQ") != null
                && workbook.getSheet("Criteria 2  COC Yes") != null;
    }

    private boolean isCocExportWorkbook(Workbook workbook) {
        if (workbook.getNumberOfSheets() == 0) return false;

        Sheet sheet = workbook.getSheetAt(0);
        Row header = findHeaderRow(sheet);
        if (header == null) return false;

        boolean hasOrganisationName = false;
        boolean hasCocStatus = false;

        for (int i = 0; i < header.getLastCellNum(); i++) {
            String colName = normalizeHeader(getCellStringValue(header.getCell(i)));

            if (colName.contains("organisation name") || colName.contains("supplier")) {
                hasOrganisationName = true;
            }

            if (colName.contains("code of conduct") || colName.contains("do you accept the code of conduct")) {
                hasCocStatus = true;
            }
        }

        return hasOrganisationName && hasCocStatus;
    }

    private Set<String> extractSuppliers(Sheet sheet) {
        Set<String> suppliers = new HashSet<>();

        Row header = findHeaderRow(sheet);
        if (header == null) return suppliers;

        int supplierCol = 0;

        for (int i = 0; i < header.getLastCellNum(); i++) {
            String colName = normalizeHeader(getCellStringValue(header.getCell(i)));

            if (colName.contains("etiquettes de lignes")
                    || colName.contains("organisation name")
                    || colName.contains("supplier")) {
                supplierCol = i;
                break;
            }
        }

        for (int i = header.getRowNum() + 1; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row == null) continue;

            String supplier = getCellStringValue(row.getCell(supplierCol)).trim();
            if (supplier.isEmpty()) continue;
            if (supplier.equalsIgnoreCase("grand total")) continue;

            suppliers.add(supplier);
        }

        return suppliers;
    }

    private Row findHeaderRow(Sheet sheet) {
        for (int r = 0; r <= Math.min(sheet.getLastRowNum(), 30); r++) {
            Row row = sheet.getRow(r);
            if (row == null) continue;

            int nonBlankCells = 0;
            boolean hasUsefulKeyword = false;

            for (int c = 0; c < row.getLastCellNum(); c++) {
                String value = normalizeHeader(getCellStringValue(row.getCell(c)));
                if (!value.isBlank()) nonBlankCells++;

                if (value.contains("organisation name")
                        || value.contains("organization name")
                        || value.contains("sustainability score")
                        || value.contains("etiquettes de lignes")
                        || value.contains("do you accept the code of conduct")
                        || value.contains("questionnaire properties")
                        || value.contains("supplier")
                        || value.contains("assessment")
                        || value.contains("rating")
                        || value.contains("score")) {
                    hasUsefulKeyword = true;
                }
            }

            if (nonBlankCells > 0 && hasUsefulKeyword) {
                return row;
            }
        }

        return null;
    }

    private String getCellStringValue(Cell cell) {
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
                        try {
                            yield BigDecimal.valueOf(cell.getNumericCellValue()).stripTrailingZeros().toPlainString();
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

    private BigDecimal getNumericCellValue(Cell cell) {
        if (cell == null) return null;

        try {
            return switch (cell.getCellType()) {
                case NUMERIC -> BigDecimal.valueOf(cell.getNumericCellValue());
                case STRING -> {
                    String value = cell.getStringCellValue();
                    if (value == null || value.trim().isEmpty()) yield null;

                    String cleaned = value.trim()
                            .replace("%", "")
                            .replace(",", ".")
                            .replaceAll("[^0-9.\\-]", "");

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

    private String normalizeSupplierName(String value) {
        if (value == null) return "";

        String normalized = value.trim().toLowerCase();
        normalized = normalized.replace("&", " and ");
        normalized = normalized.replaceAll("[^a-z0-9 ]", " ");
        normalized = normalized.replaceAll("\\b(inc|incorporated|corporation|corp|co|company|ltd|limited|llc|gmbh|spa|s p a|sa|s a|ag|bv|b v|plc|group|systems|systeme|kontakt|kg|srl|sas|ab|oy|holding)\\b", " ");
        normalized = normalized.replaceAll("\\s+", " ").trim();

        return normalized;
    }

    private String normalizeHeader(String value) {
        if (value == null) return "";
        return value.trim()
                .toLowerCase()
                .replace("é", "e")
                .replace("è", "e")
                .replace("ê", "e")
                .replace("_", " ")
                .replace("-", " ")
                .replaceAll("\\s+", " ");
    }

    private boolean containsNormalizedSupplier(Set<String> suppliers, String normalizedSupplier) {
        for (String supplier : suppliers) {
            if (normalizeSupplierName(supplier).equals(normalizedSupplier)) return true;
        }
        return false;
    }

    private BigDecimal scale2(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        return value.setScale(2, RoundingMode.HALF_UP);
    }
    private BigDecimal normalizeCriteria10(BigDecimal value) {
        if (value == null) return BigDecimal.ZERO;
        return value;
    }

    private BigDecimal averageNonNull(BigDecimal... values) {
        BigDecimal sum = BigDecimal.ZERO;
        int count = 0;

        for (BigDecimal value : values) {
            if (value != null) {
                sum = sum.add(value);
                count++;
            }
        }

        if (count == 0) return BigDecimal.ZERO;

        return sum.divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP);
    }
    private BigDecimal readCriteriaNumber(Cell cell, FormulaEvaluator evaluator) {

        if (cell == null) return BigDecimal.ZERO;

        try {

            if (cell.getCellType() == CellType.FORMULA) {

                CellValue value = evaluator.evaluate(cell);

                if (value == null) return BigDecimal.ZERO;

                if (value.getCellType() == CellType.NUMERIC) {
                    return BigDecimal.valueOf(value.getNumberValue());
                }

                if (value.getCellType() == CellType.STRING) {

                    String txt = value.getStringValue().trim();

                    if (txt.isBlank()) return BigDecimal.ZERO;
                    if (txt.equalsIgnoreCase("NA")) return BigDecimal.ZERO;

                    txt = txt.replace(",", ".")
                            .replaceAll("[^0-9.\\-]", "");

                    if (txt.isBlank()) return BigDecimal.ZERO;

                    return new BigDecimal(txt);
                }

                return BigDecimal.ZERO;
            }

            if (cell.getCellType() == CellType.NUMERIC) {
                return BigDecimal.valueOf(cell.getNumericCellValue());
            }

            if (cell.getCellType() == CellType.STRING) {

                String txt = cell.getStringCellValue().trim();

                if (txt.isBlank()) return BigDecimal.ZERO;
                if (txt.equalsIgnoreCase("NA")) return BigDecimal.ZERO;

                txt = txt.replace(",", ".")
                        .replaceAll("[^0-9.\\-]", "");

                if (txt.isBlank()) return BigDecimal.ZERO;

                return new BigDecimal(txt);
            }

            return BigDecimal.ZERO;

        } catch (Exception e) {
            return BigDecimal.ZERO;
        }
    }
    private BigDecimal mapPcfScore(String status) {
        if (status == null) return BigDecimal.ZERO;

        String s = status.trim().toLowerCase();

        if (s.contains("pcf received") || s.contains("available")) {
            return BigDecimal.TEN;
        }

        if (s.contains("calculation in progress") || s.contains("roadmap")) {
            return BigDecimal.valueOf(6);
        }

        if (s.contains("working on roadmap")) {
            return BigDecimal.valueOf(4);
        }

        if (s.contains("rejected")
                || s.contains("no timeline")
                || s.contains("no answers")
                || s.contains("issue")) {
            return BigDecimal.ZERO;
        }

        return BigDecimal.ZERO;
    }
    private BigDecimal readCriteriaNumberCached(Cell cell, FormulaEvaluator evaluator) {
        if (cell == null) return BigDecimal.ZERO;

        try {
            if (cell.getCellType() == CellType.FORMULA) {
                try {
                    CellValue value = evaluator.evaluate(cell);

                    if (value != null && value.getCellType() == CellType.NUMERIC) {
                        return BigDecimal.valueOf(value.getNumberValue());
                    }

                    if (value != null && value.getCellType() == CellType.STRING) {
                        return parseNumberText(value.getStringValue());
                    }
                } catch (Exception ignored) {
                    return BigDecimal.valueOf(cell.getNumericCellValue());
                }
            }

            if (cell.getCellType() == CellType.NUMERIC) {
                return BigDecimal.valueOf(cell.getNumericCellValue());
            }

            if (cell.getCellType() == CellType.STRING) {
                return parseNumberText(cell.getStringCellValue());
            }

            return BigDecimal.ZERO;

        } catch (Exception e) {
            return BigDecimal.ZERO;
        }
    }

    private BigDecimal parseNumberText(String text) {
        if (text == null) return BigDecimal.ZERO;

        String value = text.trim();

        if (value.isBlank()) return BigDecimal.ZERO;
        if (value.equalsIgnoreCase("NA")) return BigDecimal.ZERO;
        if (value.contains("#")) return BigDecimal.ZERO;

        value = value.replace(",", ".")
                .replaceAll("[^0-9.\\-]", "");

        if (value.isBlank() || value.equals(".") || value.equals("-")) {
            return BigDecimal.ZERO;
        }

        return new BigDecimal(value);
    }
    private BigDecimal averageList(List<BigDecimal> values) {
        if (values == null || values.isEmpty()) return BigDecimal.ZERO;

        BigDecimal sum = BigDecimal.ZERO;

        for (BigDecimal value : values) {
            if (value != null) {
                sum = sum.add(value);
            }
        }

        return sum.divide(BigDecimal.valueOf(values.size()), 2, RoundingMode.HALF_UP);
    }
    private String calculateEvaluation(BigDecimal score) {
        if (score == null) return "C";

        BigDecimal normalizedScore = score.compareTo(BigDecimal.TEN) > 0
                ? score.divide(BigDecimal.TEN, 2, RoundingMode.HALF_UP)
                : score;

        if (normalizedScore.compareTo(BigDecimal.valueOf(8)) >= 0) {
            return "A";
        }

        if (normalizedScore.compareTo(BigDecimal.valueOf(3)) >= 0) {
            return "B";
        }

        return "C";
    }
    private SupplierSustainability findExactOrCreateSupplier(
            String supplierName,
            Integer year,
            String periodLabel
    ) {
        return repository
                .findFirstByYearAndPeriodLabelAndSupplierNameIgnoreCase(
                        year,
                        periodLabel,
                        supplierName.trim()
                )
                .orElseGet(() -> SupplierSustainability.builder()
                        .supplierName(supplierName.trim())
                        .year(year)
                        .periodLabel(periodLabel)
                        .assessmentScore(BigDecimal.ZERO)
                        .complianceScore(BigDecimal.ZERO)
                        .transparencyScore(BigDecimal.ZERO)
                        .cooperationScore(BigDecimal.ZERO)
                        .finalScore(BigDecimal.ZERO)
                        .sustainabilityLevel("LOW")
                        .aiRecommendation("Risky supplier for sustainability")
                        .build()
                );
    }
}