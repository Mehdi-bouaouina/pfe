package com.leoni.platform.service;

import com.leoni.platform.dto.SustainabilityImportResultDto;
import com.leoni.platform.util.FileMultipartFile;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
public class MonthlySustainabilityAutoImportService {

    private final SustainabilityImportService sustainabilityImportService;
    private final AdminEmailService adminEmailService;

    @Value("${sustainability.auto-import.folder}")
    private String folder;

    @Value("${sustainability.auto-import.enabled:true}")
    private boolean enabled;

    public MonthlySustainabilityAutoImportService(
            SustainabilityImportService sustainabilityImportService,
            AdminEmailService adminEmailService
    ) {
        this.sustainabilityImportService = sustainabilityImportService;
        this.adminEmailService = adminEmailService;
    }

    // Production: every first day of the month at 00:00
    @Scheduled(cron = "0 0 0 1 * *", zone = "Africa/Tunis")
    public void autoImportSustainability() {

        if (!enabled) {
            System.out.println("⏸ SUSTAINABILITY AUTO IMPORT DISABLED");
            return;
        }

        System.out.println("🚀 START MONTHLY SUSTAINABILITY AUTO IMPORT");

        LocalDate currentDate = LocalDate.now();
        int year = currentDate.getYear();

        String periodLabel =
                currentDate.getMonthValue() <= 6
                        ? "S1_" + year
                        : "S2_" + year;

        String importType = "AUTO_MONTHLY";

        StringBuilder report = new StringBuilder();

        report.append("LEOSustainability monthly auto-import completed successfully.\n\n");
        report.append("Date: ").append(LocalDateTime.now()).append("\n");
        report.append("Year: ").append(year).append("\n");
        report.append("Period: ").append(periodLabel).append("\n");
        report.append("Folder: ").append(folder).append("\n\n");
        report.append("Imported criteria:\n");

        try {

            /*
             * Important import order:
             * Criteria 3.1 creates the official supplier scope first.
             */

            // =========================
            // CRITERIA 3.1
            // =========================

            Path criteria31Path =
                    Paths.get(folder, "Criteria 3.1 .xlsx");

            MultipartFile criteria31File =
                    getMultipartFile(criteria31Path, "Criteria 3.1");

            SustainabilityImportResultDto criteria31Result =
                    sustainabilityImportService.importCriteria31(
                            criteria31File,
                            year,
                            periodLabel,
                            importType
                    );

            report.append("- Criteria 3.1: ")
                    .append(criteria31Result.getImportedSuppliers())
                    .append(" suppliers\n");

            System.out.println("✅ Criteria 3.1 imported");


            // =========================
            // CRITERIA 1
            // =========================

            Path criteria1Path =
                    Paths.get(folder, "Criteria1 including 2.xlsx");

            MultipartFile criteria1File =
                    getMultipartFile(criteria1Path, "Criteria 1");

            SustainabilityImportResultDto criteria1Result =
                    sustainabilityImportService.importCriteria1(
                            criteria1File,
                            year,
                            periodLabel,
                            importType
                    );

            report.append("- Criteria 1: ")
                    .append(criteria1Result.getImportedSuppliers())
                    .append(" suppliers\n");

            System.out.println("✅ Criteria 1 imported");


            // =========================
            // CRITERIA 2
            // =========================

            Path criteria2Path =
                    Paths.get(folder, "Criteria2.xlsx");

            MultipartFile criteria2File =
                    getMultipartFile(criteria2Path, "Criteria 2");

            SustainabilityImportResultDto criteria2Result =
                    sustainabilityImportService.importCriteria2(
                            criteria2File,
                            year,
                            periodLabel,
                            importType
                    );

            report.append("- Criteria 2: ")
                    .append(criteria2Result.getImportedSuppliers())
                    .append(" suppliers\n");

            System.out.println("✅ Criteria 2 imported");


            // =========================
            // CRITERIA 3.2
            // =========================

            Path criteria32Path =
                    Paths.get(folder, "Criteria 3.2.xlsx");

            MultipartFile criteria32File =
                    getMultipartFile(criteria32Path, "Criteria 3.2");

            SustainabilityImportResultDto criteria32Result =
                    sustainabilityImportService.importCriteria32(
                            criteria32File,
                            year,
                            periodLabel,
                            importType
                    );

            report.append("- Criteria 3.2: ")
                    .append(criteria32Result.getImportedSuppliers())
                    .append(" suppliers\n");

            System.out.println("✅ Criteria 3.2 imported");


            // =========================
            // CRITERIA 4
            // =========================

            Path criteria4Path =
                    Paths.get(folder, "criteria 4.xlsx");

            MultipartFile criteria4File =
                    getMultipartFile(criteria4Path, "Criteria 4");

            SustainabilityImportResultDto criteria4Result =
                    sustainabilityImportService.importCriteria4(
                            criteria4File,
                            year,
                            periodLabel,
                            importType
                    );

            report.append("- Criteria 4: ")
                    .append(criteria4Result.getImportedSuppliers())
                    .append(" suppliers\n");

            System.out.println("✅ Criteria 4 imported");


            // =========================
            // SUCCESS
            // =========================

            report.append("\nStatus: SUCCESS ✅");

            adminEmailService.sendSustainabilityAutoImportSuccessEmail(
                    report.toString()
            );

            System.out.println("✅ MONTHLY SUSTAINABILITY AUTO IMPORT FINISHED");
            System.out.println("📧 SUCCESS EMAIL SENT TO ADMINS");
            System.out.println("📅 Year: " + year);
            System.out.println("📅 Period: " + periodLabel);

        } catch (Exception e) {

            System.out.println("❌ SUSTAINABILITY AUTO IMPORT FAILED");
            System.out.println("❌ Year: " + year);
            System.out.println("❌ Period: " + periodLabel);
            System.out.println("❌ Error: " + e.getMessage());

            e.printStackTrace();
        }
    }

    private MultipartFile getMultipartFile(
            Path path,
            String criteriaName
    ) {

        if (!Files.exists(path)) {
            throw new RuntimeException(
                    criteriaName + " file not found: " + path
            );
        }

        if (!Files.isRegularFile(path)) {
            throw new RuntimeException(
                    criteriaName + " path is not a file: " + path
            );
        }

        System.out.println(
                "📥 Importing " + criteriaName
                        + " from: " + path.getFileName()
        );

        return new FileMultipartFile(path);
    }
}