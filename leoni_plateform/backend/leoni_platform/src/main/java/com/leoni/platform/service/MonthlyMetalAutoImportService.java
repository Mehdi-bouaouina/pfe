package com.leoni.platform.service;

import com.leoni.platform.util.FileMultipartFile;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;

@Service
public class MonthlyMetalAutoImportService {

    private final ExcelImportService excelImportService;
    private final AdminEmailService adminEmailService;

    @Value("${metals.auto-import.folder}")
    private String folder;

    @Value("${metals.auto-import.enabled:true}")
    private boolean enabled;

    public MonthlyMetalAutoImportService(
            ExcelImportService excelImportService,
            AdminEmailService adminEmailService
    ) {
        this.excelImportService = excelImportService;
        this.adminEmailService = adminEmailService;
    }

    // PRODUCTION → كل أول شهر على 00:00
    @Scheduled(cron = "0 0 0 1 * *", zone = "Africa/Tunis")
    public void autoImportMetals() {

        if (!enabled) {
            System.out.println("⏸ AUTO IMPORT DISABLED");
            return;
        }

        System.out.println("🚀 START MONTHLY AUTO IMPORT");

        StringBuilder report = new StringBuilder();
        report.append("LEOmetals monthly auto-import completed successfully.\n\n");
        report.append("Date: ").append(LocalDateTime.now()).append("\n");
        report.append("Folder: ").append(folder).append("\n\n");
        report.append("Imported files:\n");

        try {
            Path metalsFolder = Paths.get(folder);

            if (!Files.exists(metalsFolder)) {
                throw new RuntimeException("Folder not found: " + folder);
            }

            List<Path> files;

            try (Stream<Path> stream = Files.list(metalsFolder)) {
                files = stream
                        .filter(Files::isRegularFile)
                        .filter(file -> {
                            String name = file.getFileName().toString().toLowerCase();
                            return name.endsWith(".xlsx") || name.endsWith(".xls");
                        })
                        .toList();
            }

            for (Path file : files) {
                System.out.println("📥 IMPORTING: " + file.getFileName());

                MultipartFile multipartFile = new FileMultipartFile(file);
                excelImportService.importMainExcel(multipartFile);

                report.append("- ").append(file.getFileName()).append("\n");

                System.out.println("✅ SUCCESS: " + file.getFileName());
            }

            report.append("\nStatus: SUCCESS ✅");

            adminEmailService.sendAutoImportSuccessEmail(report.toString());

            System.out.println("✅ MONTHLY AUTO IMPORT FINISHED");
            System.out.println("📧 SUCCESS EMAIL SENT TO ADMINS");

        } catch (Exception e) {
            System.out.println("❌ AUTO IMPORT FAILED");
            e.printStackTrace();
        }
    }
}