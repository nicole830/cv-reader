package com.intuitech.cvevaluationservice.model.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.util.List;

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
    
    
    
    public ExtractedFields() {}
    
    public ExtractedFields(List<Integer> yearsOfEmployment, List<String> skills, List<String> languages, List<String> aspirations) {
        this.yearsOfEmployment = yearsOfEmployment;
        this.skills = skills;
        this.languages = languages;
        this.aspirations = aspirations;
    }
    
    public ExtractedFields(String rawResponse) {
        this.rawResponse = rawResponse;
    }
    
    public List<Integer> getYearsOfEmployment() {
        return yearsOfEmployment;
    }
    
    public void setYearsOfEmployment(List<Integer> yearsOfEmployment) {
        this.yearsOfEmployment = yearsOfEmployment;
    }
    
    public List<String> getSkills() {
        return skills;
    }
    
    public void setSkills(List<String> skills) {
        this.skills = skills;
    }
    
    public List<String> getLanguages() {
        return languages;
    }
    
    public void setLanguages(List<String> languages) {
        this.languages = languages;
    }
    
    public List<String> getAspirations() {
        return aspirations;
    }
    
    public void setAspirations(List<String> aspirations) {
        this.aspirations = aspirations;
    }
    
    public String getRawResponse() {
        return rawResponse;
    }
    
    public void setRawResponse(String rawResponse) {
        this.rawResponse = rawResponse;
    }
}