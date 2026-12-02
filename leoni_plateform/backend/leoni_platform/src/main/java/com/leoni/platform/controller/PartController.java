package com.leoni.platform.controller;

import com.leoni.platform.dto.PartResponseDto;
import com.leoni.platform.entity.FileType;
import com.leoni.platform.entity.Part;
import com.leoni.platform.service.PartService;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import com.leoni.platform.dto.PartsOverviewDto;

@RestController
@RequestMapping("/api/parts")
@CrossOrigin(origins = "http://localhost:4200")
public class PartController {

    private final PartService partService;

    public PartController(PartService partService) {
        this.partService = partService;
    }

    @GetMapping
    public ResponseEntity<Page<PartResponseDto>> getAllParts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String plant,
            @RequestParam(required = false) FileType fileType,
            @RequestParam(required = false) String region,
            @RequestParam(required = false) String account,
            @RequestParam(required = false) String supplierName,
            @RequestParam(required = false) String category
    ) {
        return ResponseEntity.ok(
                partService.getAllParts(page, size, search, plant, fileType, region, account, supplierName, category)
        );
    }
    @GetMapping("/by-file-type")
    public ResponseEntity<Page<PartResponseDto>> getPartsByFileType(
            @RequestParam FileType fileType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(partService.getPartsByFileType(fileType, page, size));
    }

    @GetMapping("/count")
    public ResponseEntity<Long> countByFileType(@RequestParam FileType fileType) {
        return ResponseEntity.ok(partService.countByFileType(fileType));
    }

    @PostMapping
    public ResponseEntity<Part> createPart(@RequestBody Part part) {
        return ResponseEntity.ok(partService.savePart(part));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePart(@PathVariable Long id) {
        partService.deletePart(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/filters/plants")
    public ResponseEntity<List<String>> getPlants() {
        return ResponseEntity.ok(partService.getPlants());
    }
    @GetMapping("/suppliers/count")
    public Long getSuppliersCount() {
        return partService.getSuppliersCount();
    }

    @GetMapping("/regions/count")
    public Long getRegionsCount() {
        return partService.getRegionsCount();
    }

    @GetMapping("/filters/regions")
    public ResponseEntity<List<String>> getRegions() {
        return ResponseEntity.ok(partService.getRegions());
    }

    @GetMapping("/filters/accounts")
    public ResponseEntity<List<String>> getAccounts() {
        return ResponseEntity.ok(partService.getAccounts());
    }

    @GetMapping("/filters/supplier-names")
    public ResponseEntity<List<String>> getSupplierNames() {
        return ResponseEntity.ok(partService.getSupplierNames());
    }

    @GetMapping("/filters/categories")
    public ResponseEntity<List<String>> getCategories() {
        return ResponseEntity.ok(partService.getCategories());
    }
    @GetMapping("/overview")
    public ResponseEntity<PartsOverviewDto> getOverview() {
        return ResponseEntity.ok(partService.getOverview());
    }


}