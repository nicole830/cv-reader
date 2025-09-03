package com.intuitech.cvevaluationservice.exception;

import com.intuitech.cvevaluationservice.model.dto.CvEvaluationResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import java.util.concurrent.TimeoutException;

@ControllerAdvice
public class GlobalExceptionHandler {


  @ExceptionHandler(MaxUploadSizeExceededException.class)
  public ResponseEntity<CvEvaluationResponse> handleMaxSizeException(
      MaxUploadSizeExceededException exc) {

    return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
        .body(CvEvaluationResponse.error(
            "File size exceeds the maximum allowed limit of 5MB. Please upload a smaller file.",
            null));
  }

  @ExceptionHandler(UnsupportedFileTypeException.class)
  public ResponseEntity<CvEvaluationResponse> handleUnsupportedFileType(
      UnsupportedFileTypeException exc) {

    return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
        .body(CvEvaluationResponse.error(exc.getMessage(), null));
  }

  @ExceptionHandler(FileProcessingException.class)
  public ResponseEntity<CvEvaluationResponse> handleFileProcessingException(
      FileProcessingException exc) {

    return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
        .body(CvEvaluationResponse.error(exc.getMessage(), null));
  }

  @ExceptionHandler(LlmServiceException.class)
  public ResponseEntity<CvEvaluationResponse> handleLlmServiceException(
      LlmServiceException exc) {

    return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
        .body(CvEvaluationResponse.error(exc.getMessage(), null));
  }

  @ExceptionHandler(TimeoutException.class)
  public ResponseEntity<CvEvaluationResponse> handleTimeoutException(
      TimeoutException exc) {

    return ResponseEntity.status(HttpStatus.GATEWAY_TIMEOUT)
        .body(CvEvaluationResponse.error(
            "Request timeout while processing CV. Please try again.", null));
  }

  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<CvEvaluationResponse> handleIllegalArgumentException(
      IllegalArgumentException exc) {

    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
        .body(CvEvaluationResponse.error(exc.getMessage(), null));
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<CvEvaluationResponse> handleGenericException(Exception exc) {

    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
        .body(CvEvaluationResponse.error(
            "An unexpected error occurred. Please try again later.",
            null));
  }
}