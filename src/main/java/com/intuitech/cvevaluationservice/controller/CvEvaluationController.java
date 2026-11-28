package com.intuitech.cvevaluationservice.controller;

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
 *
 * <p>Kept deliberately thin: protocol adaptation and a null/empty guard only. Business failures
 * are domain exceptions thrown by {@link CvProcessingService} and translated to status codes by
 * the global exception handler.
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
   *
   * @param file CV document to process (PDF, DOC, DOCX, or TXT format); optional so a missing
   *     part produces a 400 instead of a container-level error
   * @return structured response containing extracted fields and validation results
   * @throws IllegalArgumentException if the file is missing or empty
   */
  @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<CvEvaluationResponse> uploadAndEvaluateCv(
      @RequestParam(value = "file", required = false) MultipartFile file) {

    if (file == null || file.isEmpty()) {
      throw new IllegalArgumentException("File cannot be null or empty");
    }

    CvEvaluationResponse response = cvProcessingService.processCv(file);
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }
}
