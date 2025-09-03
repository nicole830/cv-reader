package com.intuitech.cvevaluationservice.model.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;
import lombok.Data;
import lombok.NoArgsConstructor;



/**
 * Response DTO for CV evaluation API.
 * 
 * Contains processing status, extracted field data, validation results,
 * and error information for CV analysis operations.
 */
@Data
@NoArgsConstructor
public class CvEvaluationResponse {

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

  // Constructor for successful upload
  public CvEvaluationResponse(String filename) {
    this.status = "ok";
    this.message = "File uploaded successfully";
    this.filename = filename;
  }

  // Constructor for error cases
  public CvEvaluationResponse(String status, String message, String filename) {
    this.status = status;
    this.message = message;
    this.filename = filename;
  }

  // Convenience methods
  public boolean isSuccess() {
    return "success".equals(status);
  }

  public static CvEvaluationResponse success(String filename) {
    CvEvaluationResponse response = new CvEvaluationResponse();
    response.setStatus("success");
    response.setMessage("CV uploaded!");
    response.setFilename(filename);
    return response;
  }

  public static CvEvaluationResponse success(String message, ExtractedFields extractedFields) {
    CvEvaluationResponse response = new CvEvaluationResponse();
    response.setStatus("success");
    response.setMessage(message);
    response.setExtractedFields(extractedFields);
    return response;
  }

  public static CvEvaluationResponse success(String message, ExtractedFields extractedFields, ValidationResult validationResult) {
    CvEvaluationResponse response = new CvEvaluationResponse();
    response.setStatus("success");
    response.setMessage(message);
    response.setExtractedFields(extractedFields);
    response.setValidationResult(validationResult);
    return response;
  }

  public static CvEvaluationResponse error(String errorMessage, String filename) {
    CvEvaluationResponse response = new CvEvaluationResponse();
    response.setStatus("error");
    response.setMessage(errorMessage);
    response.setFilename(filename);
    return response;
  }
}