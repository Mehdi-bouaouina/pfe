package com.leoni.platform.dto;

public class ExcelImportResultDto {

    private String message;
    private String fileType;
    private int importedParts;
    private int importedMetals;

    public ExcelImportResultDto() {
    }

    public ExcelImportResultDto(String message, String fileType, int importedParts, int importedMetals) {
        this.message = message;
        this.fileType = fileType;
        this.importedParts = importedParts;
        this.importedMetals = importedMetals;
    }

    public String getMessage() {
        return message;
    }

    public String getFileType() {
        return fileType;
    }

    public int getImportedParts() {
        return importedParts;
    }

    public int getImportedMetals() {
        return importedMetals;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public void setFileType(String fileType) {
        this.fileType = fileType;
    }

    public void setImportedParts(int importedParts) {
        this.importedParts = importedParts;
    }

    public void setImportedMetals(int importedMetals) {
        this.importedMetals = importedMetals;
    }
}
