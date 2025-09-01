package com.intuitech.cvevaluationservice.model.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class ExtractedFields {
    
    @JsonProperty("work_experience")
    private String workExperience;
    
    @JsonProperty("skills")
    private String skills;
    
    @JsonProperty("languages")
    private String languages;
    
    @JsonProperty("profile")
    private String profile;
    
    public ExtractedFields() {}
    
    public ExtractedFields(String workExperience, String skills, String languages, String profile) {
        this.workExperience = workExperience;
        this.skills = skills;
        this.languages = languages;
        this.profile = profile;
    }
    
    public String getWorkExperience() {
        return workExperience;
    }
    
    public void setWorkExperience(String workExperience) {
        this.workExperience = workExperience;
    }
    
    public String getSkills() {
        return skills;
    }
    
    public void setSkills(String skills) {
        this.skills = skills;
    }
    
    public String getLanguages() {
        return languages;
    }
    
    public void setLanguages(String languages) {
        this.languages = languages;
    }
    
    public String getProfile() {
        return profile;
    }
    
    public void setProfile(String profile) {
        this.profile = profile;
    }
}