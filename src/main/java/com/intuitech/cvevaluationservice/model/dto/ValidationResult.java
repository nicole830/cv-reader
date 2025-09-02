package com.intuitech.cvevaluationservice.model.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.ArrayList;
import java.util.List;

public class ValidationResult {
    
    @JsonProperty("validations")
    private List<FieldValidation> validations;
    
    @JsonProperty("overall_valid")
    private boolean overallValid;
    
    public ValidationResult() {
        this.validations = new ArrayList<>();
        this.overallValid = true;
    }
    
    public void addValidation(String fieldName, boolean isValid, String message) {
        FieldValidation validation = new FieldValidation(fieldName, isValid, message);
        validations.add(validation);
        if (!isValid) {
            this.overallValid = false;
        }
    }
    
    public List<FieldValidation> getValidations() {
        return validations;
    }
    
    public void setValidations(List<FieldValidation> validations) {
        this.validations = validations;
        updateOverallValid();
    }
    
    public boolean isOverallValid() {
        return overallValid;
    }
    
    public void setOverallValid(boolean overallValid) {
        this.overallValid = overallValid;
    }
    
    private void updateOverallValid() {
        this.overallValid = validations.stream().allMatch(FieldValidation::isValid);
    }
    
    public static class FieldValidation {
        @JsonProperty("field_name")
        private String fieldName;
        
        @JsonProperty("is_valid")
        private boolean isValid;
        
        @JsonProperty("message")
        private String message;
        
        public FieldValidation() {}
        
        public FieldValidation(String fieldName, boolean isValid, String message) {
            this.fieldName = fieldName;
            this.isValid = isValid;
            this.message = message;
        }
        
        public String getFieldName() {
            return fieldName;
        }
        
        public void setFieldName(String fieldName) {
            this.fieldName = fieldName;
        }
        
        public boolean isValid() {
            return isValid;
        }
        
        public void setValid(boolean valid) {
            isValid = valid;
        }
        
        public String getMessage() {
            return message;
        }
        
        public void setMessage(String message) {
            this.message = message;
        }
    }
}