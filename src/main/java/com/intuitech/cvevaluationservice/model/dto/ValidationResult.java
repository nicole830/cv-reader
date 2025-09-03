package com.intuitech.cvevaluationservice.model.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
public class ValidationResult {
    
    @JsonProperty("validations")
    private List<FieldValidation> validations = new ArrayList<>();
    
    @JsonProperty("overall_valid")
    private boolean overallValid = true;
    
    public void addValidation(String fieldName, boolean isValid, String message) {
        FieldValidation validation = new FieldValidation(fieldName, isValid, message);
        validations.add(validation);
        if (!isValid) {
            this.overallValid = false;
        }
    }
    
    public void setValidations(List<FieldValidation> validations) {
        this.validations = validations;
        updateOverallValid();
    }
    
    private void updateOverallValid() {
        this.overallValid = validations.stream().allMatch(FieldValidation::isValid);
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FieldValidation {
        @JsonProperty("field_name")
        private String fieldName;
        
        @JsonProperty("is_valid")
        private boolean isValid;
        
        @JsonProperty("message")
        private String message;
    }
}