package com.intuitech.cvevaluationservice.model.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;

/**
 * Simple response DTO for CV evaluation file upload endpoint. Returns basic status confirmation for
 * uploaded files.
 */
public class CvEvaluationResponse {

  @JsonProperty("status")
  private String status;

  @JsonProperty("message")
  private String message;

  @JsonProperty("filename")
  private String filename;

  @JsonProperty("uploaded_at")
  private LocalDateTime uploadedAt;

  @JsonProperty("extracted_fields")
  private ExtractedFields extractedFields;

  @JsonProperty("validation_result")
  private ValidationResult validationResult;

  // Default constructor
  public CvEvaluationResponse() {
    this.uploadedAt = LocalDateTime.now();
  }

  // Constructor for successful upload
  public CvEvaluationResponse(String filename) {
    this();
    this.status = "ok";
    this.message = "File uploaded successfully";
    this.filename = filename;
  }

  // Constructor for error cases
  public CvEvaluationResponse(String status, String message, String filename) {
    this();
    this.status = status;
    this.message = message;
    this.filename = filename;
  }

  // Getters and Setters
  public String getStatus() {
    return status;
  }

  public void setStatus(String status) {
    this.status = status;
  }

  public String getMessage() {
    return message;
  }

  public void setMessage(String message) {
    this.message = message;
  }

  public String getFilename() {
    return filename;
  }

  public void setFilename(String filename) {
    this.filename = filename;
  }

  public LocalDateTime getUploadedAt() {
    return uploadedAt;
  }

  public void setUploadedAt(LocalDateTime uploadedAt) {
    this.uploadedAt = uploadedAt;
  }

  public ExtractedFields getExtractedFields() {
    return extractedFields;
  }

  public void setExtractedFields(ExtractedFields extractedFields) {
    this.extractedFields = extractedFields;
  }

  public ValidationResult getValidationResult() {
    return validationResult;
  }

  public void setValidationResult(ValidationResult validationResult) {
    this.validationResult = validationResult;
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