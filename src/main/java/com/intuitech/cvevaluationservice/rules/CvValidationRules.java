package com.intuitech.cvevaluationservice.rules;

import org.evrete.dsl.annotation.Rule;
import org.evrete.dsl.annotation.Where;
import com.intuitech.cvevaluationservice.model.dto.ExtractedFields;
import com.intuitech.cvevaluationservice.model.dto.ValidationResult;
import java.util.List;
import java.util.Set;
import java.util.HashSet;

/**
 * Business rule validation for CV evaluation.
 * 
 * Defines validation criteria for extracted CV fields using Evrete rules engine.
 * Rules validate:
 * - Years of employment must be 0-2 years
 * - Skills must include both Java and AI/LLM technologies  
 * - Languages must include both Hungarian and English
 * - Profile must express interest in GenAI and Java expertise
 */
public class CvValidationRules {

  @Rule
  @Where("$fields.yearsOfEmployment != null && !$fields.yearsOfEmployment.isEmpty()")
  public void validateYearsOfEmployment(ExtractedFields $fields, ValidationResult $result) {
    List<Integer> years = $fields.getYearsOfEmployment();
    Set<Integer> uniqueYears = new HashSet<>(years);
    int totalYears = uniqueYears.size();
    boolean valid = totalYears >= 0 && totalYears <= 2;

    $result.addValidation("yearsOfEmployment", valid,
        valid ? "Experience within required range (0-2 years)" :
            "Experience exceeds maximum of 2 years");
  }

  @Rule
  @Where("$fields.yearsOfEmployment == null || $fields.yearsOfEmployment.isEmpty()")
  public void validateMissingYearsOfEmployment(ExtractedFields $fields, ValidationResult $result) {
    $result.addValidation("yearsOfEmployment", false, "Years of employment not found in CV");
  }

  @Rule
  @Where("$fields.skills != null && !$fields.skills.isEmpty()")
  public void validateRequiredSkills(ExtractedFields $fields, ValidationResult $result) {
    List<String> skills = $fields.getSkills();
    boolean hasJava = hasSkillKeyword(skills, "java", "spring", "hibernate", "maven", "gradle");
    boolean hasLLMs = hasSkillKeyword(skills, "llm", "large language model", "ai", "machine learning", "nlp", "genai", "gpt", "bert");

    boolean valid = hasJava && hasLLMs;
    $result.addValidation("skills", valid,
        valid ? "Required skills (Java and AI/LLM) found" :
            "Missing required skills: Java and AI/LLM technologies");
  }

  @Rule
  @Where("$fields.skills == null || $fields.skills.isEmpty()")
  public void validateMissingSkills(ExtractedFields $fields, ValidationResult $result) {
    $result.addValidation("skills", false, "Skills section not found in CV");
  }

  @Rule
  @Where("$fields.languages != null && !$fields.languages.isEmpty()")
  public void validateRequiredLanguages(ExtractedFields $fields, ValidationResult $result) {
    List<String> languages = $fields.getLanguages();
    boolean hasHungarian = hasLanguage(languages, "hungarian", "magyar");
    boolean hasEnglish = hasLanguage(languages, "english");

    boolean valid = hasHungarian && hasEnglish;
    $result.addValidation("languages", valid,
        valid ? "Required languages (Hungarian and English) found" :
            "Missing required languages: Hungarian and English");
  }

  @Rule
  @Where("$fields.languages == null || $fields.languages.isEmpty()")
  public void validateMissingLanguages(ExtractedFields $fields, ValidationResult $result) {
    $result.addValidation("languages", false, "Languages section not found in CV");
  }

  @Rule
  @Where("$fields.aspirations != null && !$fields.aspirations.isEmpty()")
  public void validateCareerAspirations(ExtractedFields $fields, ValidationResult $result) {
    List<String> aspirations = $fields.getAspirations();
    boolean hasGenAIInterest = hasAspiration(aspirations, "genai", "gen ai", "generative ai", "ai");
    boolean hasJavaInterest = hasAspiration(aspirations, "java");

    boolean valid = hasGenAIInterest && hasJavaInterest;
    $result.addValidation("aspirations", valid,
        valid ? "Career aspirations align with GenAI and Java expertise" :
            "Profile should express interest in GenAI and Java technologies");
  }

  @Rule
  @Where("$fields.aspirations == null || $fields.aspirations.isEmpty()")
  public void validateMissingAspirations(ExtractedFields $fields, ValidationResult $result) {
    $result.addValidation("aspirations", false, "Career aspirations/profile section not found in CV");
  }

  private boolean hasSkillKeyword(List<String> skills, String... keywords) {
    for (String skill : skills) {
      String lowerSkill = skill.toLowerCase();
      for (String keyword : keywords) {
        if (lowerSkill.contains(keyword.toLowerCase())) {
          return true;
        }
      }
    }
    return false;
  }

  private boolean hasLanguage(List<String> languages, String... languageNames) {
    for (String language : languages) {
      String lowerLang = language.toLowerCase();
      for (String langName : languageNames) {
        if (lowerLang.contains(langName.toLowerCase())) {
          return true;
        }
      }
    }
    return false;
  }

  private boolean hasAspiration(List<String> aspirations, String... keywords) {
    for (String aspiration : aspirations) {
      String lowerAspiration = aspiration.toLowerCase();
      for (String keyword : keywords) {
        if (lowerAspiration.contains(keyword.toLowerCase())) {
          return true;
        }
      }
    }
    return false;
  }
}