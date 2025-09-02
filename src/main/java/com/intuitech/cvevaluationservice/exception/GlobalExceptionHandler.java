package com.intuitech.cvevaluationservice.exception;

import com.intuitech.cvevaluationservice.model.dto.CvEvaluationResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@ControllerAdvice
public class GlobalExceptionHandler {


  @ExceptionHandler(MaxUploadSizeExceededException.class)
  public ResponseEntity<CvEvaluationResponse> handleMaxSizeException(
      MaxUploadSizeExceededException exc) {

    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
        .body(CvEvaluationResponse.error(
            "File size exceeds the maximum allowed limit of 5MB. Please upload a smaller file.",
            null));
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<CvEvaluationResponse> handleGenericException(Exception exc) {

    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
        .body(CvEvaluationResponse.error(
            "An unexpected error occurred. Please try again later.",
            null));
  }
}