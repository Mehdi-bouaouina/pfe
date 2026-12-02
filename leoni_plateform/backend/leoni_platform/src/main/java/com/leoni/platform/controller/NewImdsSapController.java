package com.leoni.platform.controller;

import com.leoni.platform.dto.NewImdsSapDataResponseDto;
import com.leoni.platform.dto.NewImdsSapImportResultDto;
import com.leoni.platform.entity.NewImdsSapData;
import com.leoni.platform.entity.SourceType;
import com.leoni.platform.repository.NewImdsSapDataRepository;
import com.leoni.platform.service.NewImdsSapImportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/new-imds-sap")
@RequiredArgsConstructor
public class NewImdsSapController {

    private final NewImdsSapImportService importService;
    private final NewImdsSapDataRepository repository;

    @PostMapping("/import/imds")
    public ResponseEntity<NewImdsSapImportResultDto> importImds(
            @RequestParam("file") MultipartFile file
    ) {
        return ResponseEntity.ok(
                importService.importFile(file, SourceType.TECHNICAL)
        );
    }

    @PostMapping("/import/sap")
    public ResponseEntity<NewImdsSapImportResultDto> importSap(
            @RequestParam("file") MultipartFile file
    ) {
        return ResponseEntity.ok(
                importService.importFile(file, SourceType.COMMERCIAL)
        );
    }

    @GetMapping("/imds")
    public ResponseEntity<List<NewImdsSapDataResponseDto>> getImdsData() {
        return ResponseEntity.ok(
                repository.findBySourceTypeOrderByPartNumberAsc(SourceType.TECHNICAL)
                        .stream()
                        .map(this::mapToDto)
                        .toList()
        );
    }

    @GetMapping("/sap")
    public ResponseEntity<List<NewImdsSapDataResponseDto>> getSapData() {
        return ResponseEntity.ok(
                repository.findBySourceTypeOrderByPartNumberAsc(SourceType.COMMERCIAL)
                        .stream()
                        .map(this::mapToDto)
                        .toList()
        );
    }

    private NewImdsSapDataResponseDto mapToDto(NewImdsSapData data) {
        return NewImdsSapDataResponseDto.builder()
                .id(data.getId())
                .partNumber(data.getPartNumber())
                .metalName(data.getMetalName())
                .weight(data.getWeight())
                .sourceType(data.getSourceType().name())
                .sourceFileName(data.getSourceFileName())
                .build();
    }
}