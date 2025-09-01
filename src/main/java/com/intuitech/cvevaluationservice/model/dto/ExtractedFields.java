package com.intuitech.cvevaluationservice.model.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.util.List;

@JsonPropertyOrder({"workExperience", "skills", "languages", "aspirations", "rawResponse"})
public class ExtractedFields {
    
    @JsonProperty("work_experience")
    private List<WorkExperience> workExperience;
    
    @JsonProperty("skills")
    private List<String> skills;
    
    @JsonProperty("languages")
    private List<Language> languages;
    
    @JsonProperty("aspirations")
    private List<String> aspirations;
    
    @JsonProperty("raw_response")
    private String rawResponse;
    
    public static class WorkExperience {
        @JsonProperty("in_one_sentence")
        private String inOneSentence;
        
        
        @JsonProperty("employment_dates_type_format")
        private String employmentDatesTypeFormat;
        
        @JsonProperty("start_year")
        private String startYear;
        
        @JsonProperty("start_month")
        private String startMonth;
        
        @JsonProperty("start_day")
        private String startDay;
        
        @JsonProperty("end_year")
        private String endYear;
        
        @JsonProperty("end_month")
        private String endMonth;
        
        @JsonProperty("end_day")
        private String endDay;
        
        // Constructors, getters and setters
        public WorkExperience() {}
        
        public String getInOneSentence() { return inOneSentence; }
        public void setInOneSentence(String inOneSentence) { this.inOneSentence = inOneSentence; }
        
        
        public String getEmploymentDatesTypeFormat() { return employmentDatesTypeFormat; }
        public void setEmploymentDatesTypeFormat(String employmentDatesTypeFormat) { this.employmentDatesTypeFormat = employmentDatesTypeFormat; }
        
        public String getStartYear() { return startYear; }
        public void setStartYear(String startYear) { this.startYear = startYear; }
        
        public String getStartMonth() { return startMonth; }
        public void setStartMonth(String startMonth) { this.startMonth = startMonth; }
        
        public String getStartDay() { return startDay; }
        public void setStartDay(String startDay) { this.startDay = startDay; }
        
        public String getEndYear() { return endYear; }
        public void setEndYear(String endYear) { this.endYear = endYear; }
        
        public String getEndMonth() { return endMonth; }
        public void setEndMonth(String endMonth) { this.endMonth = endMonth; }
        
        public String getEndDay() { return endDay; }
        public void setEndDay(String endDay) { this.endDay = endDay; }
        
    }
    
    public static class Language {
        @JsonProperty("language")
        private String language;
        
        @JsonProperty("proficiency_level")
        private String proficiencyLevel;
        
        public Language() {}
        
        public String getLanguage() { return language; }
        public void setLanguage(String language) { this.language = language; }
        
        public String getProficiencyLevel() { return proficiencyLevel; }
        public void setProficiencyLevel(String proficiencyLevel) { this.proficiencyLevel = proficiencyLevel; }
    }
    
    public ExtractedFields() {}
    
    public ExtractedFields(List<WorkExperience> workExperience, List<String> skills, List<Language> languages, List<String> aspirations) {
        this.workExperience = workExperience;
        this.skills = skills;
        this.languages = languages;
        this.aspirations = aspirations;
    }
    
    public ExtractedFields(String rawResponse) {
        this.rawResponse = rawResponse;
    }
    
    public List<WorkExperience> getWorkExperience() {
        return workExperience;
    }
    
    public void setWorkExperience(List<WorkExperience> workExperience) {
        this.workExperience = workExperience;
    }
    
    public List<String> getSkills() {
        return skills;
    }
    
    public void setSkills(List<String> skills) {
        this.skills = skills;
    }
    
    public List<Language> getLanguages() {
        return languages;
    }
    
    public void setLanguages(List<Language> languages) {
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