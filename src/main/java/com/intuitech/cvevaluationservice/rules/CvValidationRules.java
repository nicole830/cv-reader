package com.intuitech.cvevaluationservice.rules;

import com.intuitech.cvevaluationservice.model.dto.ExtractedFields;
import com.intuitech.cvevaluationservice.model.dto.ValidationResult;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;
import java.util.regex.Pattern;
import org.evrete.dsl.annotation.Rule;
import org.evrete.dsl.annotation.Where;

/**
 * Business rule validation for CV evaluation.
 *
 * <p>Defines validation criteria for extracted CV fields using the Evrete rules engine:
 * <ul>
 *   <li>Professional experience must be 0-2 years</li>
 *   <li>Skills must include both Java and AI/LLM technologies</li>
 *   <li>Languages must include both Hungarian and English</li>
 *   <li>Profile must express interest in GenAI and Java</li>
 * </ul>
 *
 * <p>Keyword matching uses word boundaries instead of {@code String#contains}: plain substring
 * matching reports {@code javascript} as Java and {@code email}/{@code maintain} as AI.
 */
public class CvValidationRules {

  private static final double MAX_YEARS_OF_EXPERIENCE = 2.0;

  private static final Pattern JAVA_SKILL = keywordPattern(
      "java", "spring", "hibernate", "maven", "gradle");
  private static final Pattern AI_SKILL = keywordPattern(
      "llm", "large language model", "ai", "machine learning", "nlp", "genai", "gpt", "bert",
      "artificial intelligence");
  private static final Pattern HUNGARIAN_LANGUAGE = keywordPattern("hungarian", "magyar");
  private static final Pattern ENGLISH_LANGUAGE = keywordPattern("english");
  private static final Pattern GENAI_ASPIRATION = keywordPattern(
      "genai", "gen ai", "generative ai", "artificial intelligence", "ai");
  private static final Pattern JAVA_ASPIRATION = keywordPattern("java");

  @Rule
  @Where("$fields.yearsOfEmployment != null && !$fields.yearsOfEmployment.isEmpty()")
  public void validateYearsOfEmployment(ExtractedFields $fields, ValidationResult $result) {
    List<Integer> years = $fields.getYearsOfEmployment();
    Double reportedYears = $fields.getTotalYearsOfEmployment();

    boolean estimatedFromYearList = reportedYears == null || reportedYears < 0;
    double totalYears = estimatedFromYearList
        ? estimateCoveredYears(years)
        : reportedYears;

    boolean valid = totalYears <= MAX_YEARS_OF_EXPERIENCE;
    String basis = estimatedFromYearList ? " (estimated from the extracted year list)" : "";

    $result.addValidation("yearsOfEmployment", valid,
        valid
            ? "Experience within required range (0-2 years): " + formatYears(totalYears) + basis
            : "Experience exceeds maximum of 2 years: " + formatYears(totalYears) + basis);
  }

  @Rule
  @Where("$fields.yearsOfEmployment == null || $fields.yearsOfEmployment.isEmpty()")
  public void validateMissingYearsOfEmployment(ExtractedFields $fields, ValidationResult $result) {
    $result.addValidation("yearsOfEmployment", false, "Years of employment not found in CV");
  }

  @Rule
  @Where("$fields.skills != null && !$fields.skills.isEmpty()")
  public void validateRequiredSkills(ExtractedFields $fields, ValidationResult $result) {
    boolean hasJava = anyMatch($fields.getSkills(), JAVA_SKILL);
    boolean hasAi = anyMatch($fields.getSkills(), AI_SKILL);

    boolean valid = hasJava && hasAi;
    $result.addValidation("skills", valid,
        valid ? "Required skills (Java and AI/LLM) found"
            : "Missing required skills: " + describeMissing(hasJava, hasAi, "Java", "AI/LLM"));
  }

  @Rule
  @Where("$fields.skills == null || $fields.skills.isEmpty()")
  public void validateMissingSkills(ExtractedFields $fields, ValidationResult $result) {
    $result.addValidation("skills", false, "Skills section not found in CV");
  }

  @Rule
  @Where("$fields.languages != null && !$fields.languages.isEmpty()")
  public void validateRequiredLanguages(ExtractedFields $fields, ValidationResult $result) {
    boolean hasHungarian = anyMatch($fields.getLanguages(), HUNGARIAN_LANGUAGE);
    boolean hasEnglish = anyMatch($fields.getLanguages(), ENGLISH_LANGUAGE);

    boolean valid = hasHungarian && hasEnglish;
    $result.addValidation("languages", valid,
        valid ? "Required languages (Hungarian and English) found"
            : "Missing required languages: "
                + describeMissing(hasHungarian, hasEnglish, "Hungarian", "English"));
  }

  @Rule
  @Where("$fields.languages == null || $fields.languages.isEmpty()")
  public void validateMissingLanguages(ExtractedFields $fields, ValidationResult $result) {
    $result.addValidation("languages", false, "Languages section not found in CV");
  }

  @Rule
  @Where("$fields.aspirations != null && !$fields.aspirations.isEmpty()")
  public void validateCareerAspirations(ExtractedFields $fields, ValidationResult $result) {
    boolean hasGenAiInterest = anyMatch($fields.getAspirations(), GENAI_ASPIRATION);
    boolean hasJavaInterest = anyMatch($fields.getAspirations(), JAVA_ASPIRATION);

    boolean valid = hasGenAiInterest && hasJavaInterest;
    $result.addValidation("aspirations", valid,
        valid ? "Career aspirations align with GenAI and Java expertise"
            : "Profile should express interest in "
                + describeMissing(hasGenAiInterest, hasJavaInterest, "GenAI", "Java")
                + " technologies");
  }

  @Rule
  @Where("$fields.aspirations == null || $fields.aspirations.isEmpty()")
  public void validateMissingAspirations(ExtractedFields $fields, ValidationResult $result) {
    $result.addValidation("aspirations", false,
        "Career aspirations/profile section not found in CV");
  }

  /**
   * Builds a case-insensitive pattern that only matches whole words/phrases, so skill names
   * embedded in longer words are not counted.
   */
  private static Pattern keywordPattern(String... keywords) {
    StringBuilder regex = new StringBuilder("(?<![\\p{L}\\p{N}])(");
    for (int i = 0; i < keywords.length; i++) {
      if (i > 0) {
        regex.append('|');
      }
      regex.append(Pattern.quote(keywords[i]));
    }
    regex.append(")(?![\\p{L}\\p{N}])");
    return Pattern.compile(regex.toString(), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
  }

  private static boolean anyMatch(List<String> values, Pattern pattern) {
    if (values == null) {
      return false;
    }
    for (String value : values) {
      if (value != null && pattern.matcher(value.toLowerCase(Locale.ROOT)).find()) {
        return true;
      }
    }
    return false;
  }

  /**
   * Fallback used when the LLM does not report a total: counts the calendar years covered by
   * the extracted year list ({@code max - min + 1}). Never negative, and an empty list counts
   * as zero. This is an approximation - the primary path is the value reported by the model.
   */
  private static double estimateCoveredYears(List<Integer> years) {
    TreeSet<Integer> distinctYears = new TreeSet<>();
    for (Integer year : years) {
      if (year != null && year > 0) {
        distinctYears.add(year);
      }
    }
    if (distinctYears.isEmpty()) {
      return 0;
    }
    return distinctYears.last() - distinctYears.first() + 1;
  }

  private static String describeMissing(boolean firstPresent, boolean secondPresent,
      String firstLabel, String secondLabel) {
    if (!firstPresent && !secondPresent) {
      return firstLabel + " and " + secondLabel;
    }
    return firstPresent ? secondLabel : firstLabel;
  }

  private static String formatYears(double years) {
    if (years == Math.floor(years)) {
      return String.valueOf((long) years);
    }
    return String.format(Locale.ROOT, "%.1f", years);
  }
}
