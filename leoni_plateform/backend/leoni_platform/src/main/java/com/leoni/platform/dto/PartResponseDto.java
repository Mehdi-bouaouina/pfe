package com.leoni.platform.dto;

public class PartResponseDto {

    private Long id;
    private String systemName;
    private String partNumber;
    private String leoniPNumber;
    private String partName;
    private String plant;
    private String region;
    private String supplierPn;
    private String materialGroup;
    private Double quantity;
    private String mdmNumber;
    private String status;
    private String fileType;

    private String category;
    private String supplierNumber;
    private String supplierName;
    private String motherCompany;
    private String account;

    public PartResponseDto() {
    }

    public PartResponseDto(
            Long id,
            String systemName,
            String partNumber,
            String leoniPNumber,
            String partName,
            String plant,
            String region,
            String supplierPn,
            String materialGroup,
            Double quantity,
            String mdmNumber,
            String status,
            String fileType,
            String category,
            String supplierNumber,
            String supplierName,
            String motherCompany,
            String account
    ) {
        this.id = id;
        this.systemName = systemName;
        this.partNumber = partNumber;
        this.leoniPNumber = leoniPNumber;
        this.partName = partName;
        this.plant = plant;
        this.region = region;
        this.supplierPn = supplierPn;
        this.materialGroup = materialGroup;
        this.quantity = quantity;
        this.mdmNumber = mdmNumber;
        this.status = status;
        this.fileType = fileType;
        this.category = category;
        this.supplierNumber = supplierNumber;
        this.supplierName = supplierName;
        this.motherCompany = motherCompany;
        this.account = account;
    }

    public Long getId() {
        return id;
    }

    public String getSystemName() {
        return systemName;
    }

    public String getPartNumber() {
        return partNumber;
    }

    public String getLeoniPNumber() {
        return leoniPNumber;
    }

    public String getPartName() {
        return partName;
    }

    public String getPlant() {
        return plant;
    }

    public String getRegion() {
        return region;
    }

    public String getSupplierPn() {
        return supplierPn;
    }

    public String getMaterialGroup() {
        return materialGroup;
    }

    public Double getQuantity() {
        return quantity;
    }

    public String getMdmNumber() {
        return mdmNumber;
    }

    public String getStatus() {
        return status;
    }

    public String getFileType() {
        return fileType;
    }

    public String getCategory() {
        return category;
    }

    public String getSupplierNumber() {
        return supplierNumber;
    }

    public String getSupplierName() {
        return supplierName;
    }

    public String getMotherCompany() {
        return motherCompany;
    }

    public String getAccount() {
        return account;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setSystemName(String systemName) {
        this.systemName = systemName;
    }

    public void setPartNumber(String partNumber) {
        this.partNumber = partNumber;
    }

    public void setLeoniPNumber(String leoniPNumber) {
        this.leoniPNumber = leoniPNumber;
    }

    public void setPartName(String partName) {
        this.partName = partName;
    }

    public void setPlant(String plant) {
        this.plant = plant;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public void setSupplierPn(String supplierPn) {
        this.supplierPn = supplierPn;
    }

    public void setMaterialGroup(String materialGroup) {
        this.materialGroup = materialGroup;
    }

    public void setQuantity(Double quantity) {
        this.quantity = quantity;
    }

    public void setMdmNumber(String mdmNumber) {
        this.mdmNumber = mdmNumber;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setFileType(String fileType) {
        this.fileType = fileType;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public void setSupplierNumber(String supplierNumber) {
        this.supplierNumber = supplierNumber;
    }

    public void setSupplierName(String supplierName) {
        this.supplierName = supplierName;
    }

    public void setMotherCompany(String motherCompany) {
        this.motherCompany = motherCompany;
    }

    public void setAccount(String account) {
        this.account = account;
    }
}