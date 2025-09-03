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

@RestController
@RequestMapping("/api/cv")
public class CvEvaluationController {

  private final CvProcessingService cvProcessingService;

  public CvEvaluationController(CvProcessingService cvProcessingService) {
    this.cvProcessingService = cvProcessingService;
  }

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