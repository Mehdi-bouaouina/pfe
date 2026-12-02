package com.leoni.platform.controller;

import com.leoni.platform.dto.MetalAccountPercentageDto;
import com.leoni.platform.dto.MetalAccountWeightDto;
import com.leoni.platform.dto.MetalDetailResponseDto;
import com.leoni.platform.dto.MetalSummaryDto;
import com.leoni.platform.dto.MetalsOverviewDto;
import com.leoni.platform.entity.MetalDetail;
import com.leoni.platform.entity.SourceType;
import com.leoni.platform.service.MetalAccountSummaryService;
import com.leoni.platform.service.MetalDetailService;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/metals")
@CrossOrigin(origins = "http://localhost:4200")
public class MetalDetailController {

    private final MetalDetailService metalDetailService;
    private final MetalAccountSummaryService metalAccountSummaryService;

    public MetalDetailController(
            MetalDetailService metalDetailService,
            MetalAccountSummaryService metalAccountSummaryService
    ) {
        this.metalDetailService = metalDetailService;
        this.metalAccountSummaryService = metalAccountSummaryService;
    }

    @GetMapping
    public List<MetalDetail> getAll() {
        return metalDetailService.getAll();
    }

    @GetMapping("/overview")
    public MetalsOverviewDto getOverview() {
        return metalDetailService.getOverview();
    }

    @GetMapping("/summary")
    public List<MetalSummaryDto> getSummary() {
        return metalDetailService.getMetalSummaries();
    }

    @GetMapping("/filters/regions")
    public List<String> getMetalRegions() {
        return metalDetailService.getDistinctRegions();
    }

    @GetMapping("/filters/mother-companies")
    public List<String> getMetalMotherCompanies() {
        return metalDetailService.getDistinctMotherCompanies();
    }

    @GetMapping("/rows")
    public Page<MetalDetailResponseDto> getMetalRows(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String metalName,
            @RequestParam(required = false) String plant,
            @RequestParam(required = false) String region,
            @RequestParam(required = false) String supplier,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String account,
            @RequestParam(required = false) String materialGroup,
            @RequestParam(required = false) SourceType sourceType
    ) {
        return metalDetailService.searchMetalRows(
                page,
                size,
                search,
                metalName,
                plant,
                region,
                supplier,
                category,
                account,
                materialGroup,
                sourceType
        );
    }

    @GetMapping("/{metalName}/accounts/weight")
    public List<MetalAccountWeightDto> getWeightByAccount(@PathVariable String metalName) {
        return metalAccountSummaryService.getWeightByAccount(metalName);
    }

    @GetMapping("/{metalName}/accounts/percentage")
    public List<MetalAccountPercentageDto> getPercentageByAccount(@PathVariable String metalName) {
        return metalAccountSummaryService.getPercentageByAccount(metalName);
    }

    @GetMapping("/{metalName}/accounts/weight/technical")
    public List<MetalAccountWeightDto> getTechnicalWeight(@PathVariable String metalName) {
        return metalAccountSummaryService.getWeightByAccountAndSourceType(metalName, SourceType.TECHNICAL);
    }

    @GetMapping("/{metalName}/accounts/weight/commercial")
    public List<MetalAccountWeightDto> getCommercialWeight(@PathVariable String metalName) {
        return metalAccountSummaryService.getWeightByAccountAndSourceType(metalName, SourceType.COMMERCIAL);
    }

    @GetMapping("/part/{partId}")
    public List<MetalDetail> getByPartId(@PathVariable Long partId) {
        return metalDetailService.getByPartId(partId);
    }

    @GetMapping("/part-number/{partNumber}")
    public List<MetalDetail> getByPartNumber(@PathVariable String partNumber) {
        return metalDetailService.getByPartNumber(partNumber);
    }

    @GetMapping("/totals/technical")
    public Double getTechnicalTotalWeight() {
        return metalDetailService.getTotalTechnicalWeight();
    }

    @GetMapping("/totals/commercial")
    public Double getCommercialTotalWeight() {
        return metalDetailService.getTotalCommercialWeight();
    }

    @GetMapping("/totals/{metalName}/technical")
    public Double getTechnicalWeightByMetal(@PathVariable String metalName) {
        return metalDetailService.getWeightByMetalAndSource(metalName, SourceType.TECHNICAL);
    }

    @GetMapping("/totals/{metalName}/commercial")
    public Double getCommercialWeightByMetal(@PathVariable String metalName) {
        return metalDetailService.getWeightByMetalAndSource(metalName, SourceType.COMMERCIAL);
    }

    @PostMapping
    public MetalDetail create(@RequestBody MetalDetail metalDetail) {
        return metalDetailService.save(metalDetail);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        metalDetailService.delete(id);
    }

    @GetMapping("/accounts/count")
    public Long getGlobalAccountsCount() {

        return metalAccountSummaryService
                .getGlobalCommercialAccountsCount();
    }
}