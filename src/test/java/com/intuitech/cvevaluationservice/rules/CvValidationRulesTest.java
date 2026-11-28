package com.intuitech.cvevaluationservice.rules;

import com.intuitech.cvevaluationservice.model.dto.ExtractedFields;
import com.intuitech.cvevaluationservice.model.dto.ValidationResult;
import org.evrete.KnowledgeService;
import org.evrete.api.Knowledge;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;

class CvValidationRulesTest {

    private static Knowledge knowledge;
    private static KnowledgeService service;

    @BeforeAll
    static void initRules() {
        try {
            service = new KnowledgeService();
            knowledge = service.newKnowledge("JAVA-CLASS", CvValidationRules.class);
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize validation knowledge", e);
        }
    }

    @AfterAll
    static void shutdownRules() {
        if (service != null) {
            service.shutdown();
        }
    }

    private ValidationResult fire(ExtractedFields fields) {
        ValidationResult result = new ValidationResult();
        knowledge.newStatelessSession()
            .insert(fields, result)
            .fire();
        return result;
    }

    @Test
    void validateYearsOfEmployment_ValidRange_Passes() {
        ExtractedFields fields = new ExtractedFields();
        fields.setYearsOfEmployment(Arrays.asList(2023, 2024));
        
        ValidationResult result = new ValidationResult();
        
        knowledge.newStatelessSession()
            .insert(fields, result)
            .fire();

        assertTrue(result.getValidations().stream()
            .anyMatch(v -> "yearsOfEmployment".equals(v.getFieldName()) && v.isValid()));
    }

    @Test
    void validateYearsOfEmployment_ExceedsRange_Fails() {
        ExtractedFields fields = new ExtractedFields();
        fields.setYearsOfEmployment(Arrays.asList(2020, 2021, 2022, 2023, 2024));
        
        ValidationResult result = new ValidationResult();
        
        knowledge.newStatelessSession()
            .insert(fields, result)
            .fire();

        assertTrue(result.getValidations().stream()
            .anyMatch(v -> "yearsOfEmployment".equals(v.getFieldName()) && !v.isValid()));
    }

    @Test
    void validateRequiredSkills_HasJavaAndAI_Passes() {
        ExtractedFields fields = new ExtractedFields();
        fields.setSkills(Arrays.asList("Java", "Spring", "Machine Learning", "AI"));
        
        ValidationResult result = new ValidationResult();
        
        knowledge.newStatelessSession()
            .insert(fields, result)
            .fire();

        assertTrue(result.getValidations().stream()
            .anyMatch(v -> "skills".equals(v.getFieldName()) && v.isValid()));
    }

    @Test
    void validateRequiredSkills_MissingAI_Fails() {
        ExtractedFields fields = new ExtractedFields();
        fields.setSkills(Arrays.asList("Java", "Spring", "SQL"));
        
        ValidationResult result = new ValidationResult();
        
        knowledge.newStatelessSession()
            .insert(fields, result)
            .fire();

        assertTrue(result.getValidations().stream()
            .anyMatch(v -> "skills".equals(v.getFieldName()) && !v.isValid()));
    }

    @Test
    void validateRequiredLanguages_HasBothLanguages_Passes() {
        ExtractedFields fields = new ExtractedFields();
        fields.setLanguages(Arrays.asList("English", "Hungarian", "German"));
        
        ValidationResult result = new ValidationResult();
        
        knowledge.newStatelessSession()
            .insert(fields, result)
            .fire();

        assertTrue(result.getValidations().stream()
            .anyMatch(v -> "languages".equals(v.getFieldName()) && v.isValid()));
    }

    @Test
    void validateRequiredLanguages_MissingHungarian_Fails() {
        ExtractedFields fields = new ExtractedFields();
        fields.setLanguages(Arrays.asList("English", "German"));
        
        ValidationResult result = new ValidationResult();
        
        knowledge.newStatelessSession()
            .insert(fields, result)
            .fire();

        assertTrue(result.getValidations().stream()
            .anyMatch(v -> "languages".equals(v.getFieldName()) && !v.isValid()));
    }

    @Test
    void validateCareerAspirations_HasBothInterests_Passes() {
        ExtractedFields fields = new ExtractedFields();
        fields.setAspirations(Arrays.asList("I want to become a GenAI expert", "Java development interests me"));
        
        ValidationResult result = new ValidationResult();
        
        knowledge.newStatelessSession()
            .insert(fields, result)
            .fire();

        assertTrue(result.getValidations().stream()
            .anyMatch(v -> "aspirations".equals(v.getFieldName()) && v.isValid()));
    }

    @Test
    void validateYearsOfEmployment_ReportedTotalWins() {
        // 2015-2017 is a 2-year stint: 3 calendar years, but only 2 years of experience.
        ExtractedFields fields = new ExtractedFields();
        fields.setYearsOfEmployment(Arrays.asList(2015, 2016, 2017));
        fields.setTotalYearsOfEmployment(2.0);

        ValidationResult result = fire(fields);

        assertTrue(result.getValidations().stream()
            .anyMatch(v -> "yearsOfEmployment".equals(v.getFieldName()) && v.isValid()));
    }

    @Test
    void validateYearsOfEmployment_FallbackCountsSpanNotListSize() {
        // No reported total: [2020, 2022] is two list entries but a 3-year span with a gap.
        ExtractedFields fields = new ExtractedFields();
        fields.setYearsOfEmployment(Arrays.asList(2020, 2022));

        ValidationResult result = fire(fields);

        assertTrue(result.getValidations().stream()
            .anyMatch(v -> "yearsOfEmployment".equals(v.getFieldName()) && !v.isValid()));
    }

    @Test
    void validateRequiredSkills_DoesNotCountSkillInsideAnotherWord() {
        // "javascript" must not count as Java, "email marketing" must not count as AI.
        ExtractedFields fields = new ExtractedFields();
        fields.setSkills(Arrays.asList("javascript", "email marketing"));

        ValidationResult result = fire(fields);

        assertTrue(result.getValidations().stream()
            .anyMatch(v -> "skills".equals(v.getFieldName()) && !v.isValid()));
    }

    @Test
    void validateCareerAspirations_DoesNotMatchAiInsideOtherWords() {
        ExtractedFields fields = new ExtractedFields();
        fields.setAspirations(Arrays.asList("paid sabbatical", "java"));

        ValidationResult result = fire(fields);

        assertTrue(result.getValidations().stream()
            .anyMatch(v -> "aspirations".equals(v.getFieldName()) && !v.isValid()));
    }

    @Test
    void validateMissingFields_ReturnsFailures() {
        ExtractedFields fields = new ExtractedFields();
        fields.setYearsOfEmployment(Collections.emptyList());
        fields.setSkills(Collections.emptyList());
        fields.setLanguages(Collections.emptyList());
        fields.setAspirations(Collections.emptyList());
        
        ValidationResult result = new ValidationResult();
        
        knowledge.newStatelessSession()
            .insert(fields, result)
            .fire();

        assertTrue(result.getValidations().stream()
            .anyMatch(v -> "yearsOfEmployment".equals(v.getFieldName()) && !v.isValid()));
        assertTrue(result.getValidations().stream()
            .anyMatch(v -> "skills".equals(v.getFieldName()) && !v.isValid()));
        assertTrue(result.getValidations().stream()
            .anyMatch(v -> "languages".equals(v.getFieldName()) && !v.isValid()));
        assertTrue(result.getValidations().stream()
            .anyMatch(v -> "aspirations".equals(v.getFieldName()) && !v.isValid()));
    }
}