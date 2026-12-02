package com.leoni.platform.controller;

import com.leoni.platform.dto.PartMetalComparisonDto;
import com.leoni.platform.dto.PartMetalComparisonPageDto;
import com.leoni.platform.service.PartMetalComparisonService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/metals/comparison")
@CrossOrigin(origins = "http://localhost:4200")
public class PartMetalComparisonController {

    private final PartMetalComparisonService comparisonService;

    public PartMetalComparisonController(PartMetalComparisonService comparisonService) {
        this.comparisonService = comparisonService;
    }

    @GetMapping
    public ResponseEntity<PartMetalComparisonPageDto> getComparisonPage(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String search
    ) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(comparisonService.getComparisonPage(search, pageable));
    }

    @GetMapping("/{partNumber}")
    public ResponseEntity<PartMetalComparisonDto> getComparison(@PathVariable String partNumber) {
        return ResponseEntity.ok(comparisonService.getComparisonByPartNumber(partNumber));
    }
}