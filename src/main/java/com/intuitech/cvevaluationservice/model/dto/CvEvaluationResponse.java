package com.intuitech.cvevaluationservice.model.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response DTO for the CV evaluation API.
 */
@Data
@NoArgsConstructor
public class CvEvaluationResponse {

  public static final String STATUS_SUCCESS = "success";
  public static final String STATUS_ERROR = "error";

  @JsonProperty("status")
  private String status;

  @JsonProperty("message")
  private String message;

  @JsonProperty("filename")
  private String filename;

  @JsonProperty("uploaded_at")
  private LocalDateTime uploadedAt = LocalDateTime.now();

  @JsonProperty("extracted_fields")
  private ExtractedFields extractedFields;

  @JsonProperty("validation_result")
  private ValidationResult validationResult;

  public boolean isSuccess() {
    return STATUS_SUCCESS.equals(status);
  }

  public static CvEvaluationResponse success(String message, ExtractedFields extractedFields,
      ValidationResult validationResult) {
    CvEvaluationResponse response = new CvEvaluationResponse();
    response.setStatus(STATUS_SUCCESS);
    response.setMessage(message);
    response.setExtractedFields(extractedFields);
    response.setValidationResult(validationResult);
    return response;
  }

  public static CvEvaluationResponse error(String errorMessage, String filename) {
    CvEvaluationResponse response = new CvEvaluationResponse();
    response.setStatus(STATUS_ERROR);
    response.setMessage(errorMessage);
    response.setFilename(filename);
    return response;
  }
}
