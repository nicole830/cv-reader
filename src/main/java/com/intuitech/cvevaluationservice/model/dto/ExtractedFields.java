package com.intuitech.cvevaluationservice.model.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonPropertyOrder({"yearsOfEmployment", "skills", "languages", "aspirations", "rawResponse"})
public class ExtractedFields {
    
    @JsonProperty("years_of_employment")
    private List<Integer> yearsOfEmployment;
    
    @JsonProperty("skills")
    private List<String> skills;
    
    @JsonProperty("languages")
    private List<String> languages;
    
    @JsonProperty("aspirations")
    private List<String> aspirations;
    
    @JsonProperty("raw_response")
    private String rawResponse;
    
    public ExtractedFields(String rawResponse) {
        this.rawResponse = rawResponse;
    }
}