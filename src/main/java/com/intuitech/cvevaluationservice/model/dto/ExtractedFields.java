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
@JsonPropertyOrder({"years_of_employment", "total_years_of_employment", "skills", "languages",
    "aspirations"})
public class ExtractedFields {

  @JsonProperty("years_of_employment")
  private List<Integer> yearsOfEmployment;

  /**
   * Professional experience in years as reported by the LLM, computed from the real date
   * ranges (overlaps merged, gaps ignored). Preferred over counting calendar years, which
   * cannot distinguish a 2-year stint from a 3-year span with a gap.
   */
  @JsonProperty("total_years_of_employment")
  private Double totalYearsOfEmployment;

  @JsonProperty("skills")
  private List<String> skills;

  @JsonProperty("languages")
  private List<String> languages;

  @JsonProperty("aspirations")
  private List<String> aspirations;
}
