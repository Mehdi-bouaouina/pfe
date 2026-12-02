package com.leoni.platform.controller;

import com.leoni.platform.dto.ExcelImportResultDto;
import com.leoni.platform.service.ExcelImportService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/import")
@CrossOrigin(origins = "http://localhost:4200")
public class ExcelImportController {

    private final ExcelImportService excelImportService;

    public ExcelImportController(ExcelImportService excelImportService) {
        this.excelImportService = excelImportService;
    }

    @PostMapping(
            value = "/metals",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ExcelImportResultDto> importMetals(
            @RequestParam("file") MultipartFile file
    ) {
        ExcelImportResultDto result = excelImportService.importMainExcel(file);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)



                   .body(result);
    }
}