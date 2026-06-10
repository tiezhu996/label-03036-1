package com.busfleet.attendance.vo;

import lombok.Data;
import java.util.ArrayList;
import java.util.List;

@Data
public class ImportResultVO {
    private int successCount;
    private int insertCount;
    private int updateCount;
    private int failCount;
    private List<ImportError> errors = new ArrayList<>();

    @Data
    public static class ImportError {
        private int rowNumber;
        private String fieldName;
        private String errorMessage;

        public ImportError(int rowNumber, String fieldName, String errorMessage) {
            this.rowNumber = rowNumber;
            this.fieldName = fieldName;
            this.errorMessage = errorMessage;
        }
    }

    public void addError(int rowNumber, String fieldName, String errorMessage) {
        errors.add(new ImportError(rowNumber, fieldName, errorMessage));
        failCount++;
    }

    public void incrementSuccess() {
        successCount++;
    }
    
    public void incrementInsert() {
        insertCount++;
        successCount++;
    }
    
    public void incrementUpdate() {
        updateCount++;
        successCount++;
    }
}
