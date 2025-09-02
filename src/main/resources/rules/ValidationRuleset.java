import org.evrete.dsl.annotation.Rule;
import org.evrete.dsl.annotation.Where;
import com.intuitech.cvevaluationservice.model.dto.ExtractedFields;
import com.intuitech.cvevaluationservice.model.dto.ValidationResult;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.util.Arrays;

public class ValidationRuleset {
    
    private static final List<String> JAVA_KEYWORDS = Arrays.asList("java", "spring", "hibernate", "maven", "gradle");
    private static final List<String> LLM_KEYWORDS = Arrays.asList("llm", "large language model", "ai", "machine learning", "nlp", "genai", "gpt", "bert");
    
    @Rule
    public void validateYearsOfEmployment(ExtractedFields $fields, ValidationResult $result) {
        List<Integer> years = $fields.getYearsOfEmployment();
        if (years != null && !years.isEmpty()) {
            Set<Integer> uniqueYears = new HashSet<>(years);
            int totalYears = uniqueYears.size();
            boolean valid = totalYears >= 0 && totalYears <= 2;
            $result.addValidation("yearsOfEmployment", valid, 
                valid ? "Total years of employment (" + totalYears + ") are within 0-2 years range" : 
                       "Total years of employment (" + totalYears + ") must be between 0 and 2 years");
        } else {
            $result.addValidation("yearsOfEmployment", false, "No years of employment found");
        }
    }
    
    @Rule
    public void validateRequiredSkills(ExtractedFields $fields, ValidationResult $result) {
        List<String> skills = $fields.getSkills();
        boolean hasJava = false;
        boolean hasLLMs = false;
        
        if (skills != null) {
            for (String skill : skills) {
                String lowerSkill = skill.toLowerCase();
                
                for (String javaKeyword : JAVA_KEYWORDS) {
                    if (lowerSkill.contains(javaKeyword)) {
                        hasJava = true;
                        break;
                    }
                }
                
                for (String llmKeyword : LLM_KEYWORDS) {
                    if (lowerSkill.contains(llmKeyword)) {
                        hasLLMs = true;
                        break;
                    }
                }
            }
        }
        
        boolean valid = hasJava && hasLLMs;
        $result.addValidation("skills", valid, 
            valid ? "Required skills (Java and LLMs) are present" : 
                   "Must include both Java and LLM/AI related skills");
    }
    
    @Rule
    public void validateRequiredLanguages(ExtractedFields $fields, ValidationResult $result) {
        List<String> languages = $fields.getLanguages();
        boolean hasHungarian = false;
        boolean hasEnglish = false;
        
        if (languages != null) {
            for (String language : languages) {
                String lowerLang = language.toLowerCase();
                if (lowerLang.contains("hungarian") || lowerLang.contains("magyar")) {
                    hasHungarian = true;
                }
                if (lowerLang.contains("english")) {
                    hasEnglish = true;
                }
            }
        }
        
        boolean valid = hasHungarian && hasEnglish;
        $result.addValidation("languages", valid, 
            valid ? "Required languages (Hungarian and English) are present" : 
                   "Must include both Hungarian and English languages");
    }
    
    @Rule
    public void validateAspirations(ExtractedFields $fields, ValidationResult $result) {
        List<String> aspirations = $fields.getAspirations();
        boolean hasGenAIInterest = false;
        boolean hasJavaInterest = false;
        
        if (aspirations != null) {
            for (String aspiration : aspirations) {
                String lowerAspiration = aspiration.toLowerCase();
                if (lowerAspiration.contains("genai") || lowerAspiration.contains("gen ai") ||
                    lowerAspiration.contains("generative ai") || lowerAspiration.contains("ai")) {
                    hasGenAIInterest = true;
                }
                if (lowerAspiration.contains("java")) {
                    hasJavaInterest = true;
                }
            }
        }
        
        boolean valid = hasGenAIInterest && hasJavaInterest;
        $result.addValidation("aspirations", valid, 
            valid ? "Profile shows interest in both GenAI and Java" : 
                   "Profile should mention aspirations in GenAI and Java");
    }
}