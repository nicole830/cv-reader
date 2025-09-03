package com.intuitech.cvevaluationservice.controller;

import com.intuitech.cvevaluationservice.exception.FileProcessingException;
import com.intuitech.cvevaluationservice.exception.LlmServiceException;
import com.intuitech.cvevaluationservice.exception.UnsupportedFileTypeException;
import com.intuitech.cvevaluationservice.model.dto.CvEvaluationResponse;
import com.intuitech.cvevaluationservice.service.CvProcessingService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * REST API controller for CV evaluation services.
 * Provides endpoints for uploading and analyzing CV documents using AI-powered
 * field extraction and business rule validation.
 * All endpoints return structured JSON responses with extracted fields and
 * validation results according to predefined business criteria.
 */
@RestController
@RequestMapping("/api/cv")
public class CvEvaluationController {

  private final CvProcessingService cvProcessingService;

  public CvEvaluationController(CvProcessingService cvProcessingService) {
    this.cvProcessingService = cvProcessingService;
  }

  /**
   * Uploads and evaluates a CV document.
   * Accepts CV files in supported formats, extracts key fields using AI,
   * and validates the data against business rules for talent assessment.

   * @param file CV document to process (PDF, DOC, DOCX, or TXT format)
   * @return structured response containing extracted fields and validation results
   * @throws IllegalArgumentException if file is null or empty
   * @throws UnsupportedFileTypeException if file format is not supported
   * @throws FileProcessingException if text extraction fails
   * @throws LlmServiceException if AI processing fails
   */
  @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<CvEvaluationResponse> uploadAndEvaluateCv(
      @RequestParam("file") MultipartFile file) {

    if (file == null || file.isEmpty()) {
      throw new IllegalArgumentException("File cannot be null or empty");
    }

    CvEvaluationResponse response = cvProcessingService.processCv(file);
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

}