package com.intuitech.cvevaluationservice.exception;

import com.intuitech.cvevaluationservice.model.dto.CvEvaluationResponse;
import com.intuitech.cvevaluationservice.properties.UploadProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;

/**
 * Maps domain exceptions to HTTP status codes.
 *
 * <p>Message hygiene: only messages written for clients are returned. Unexpected failures get a
 * fixed message while the details are logged server-side, so stack traces and upstream error
 * bodies never reach the caller.
 */
@ControllerAdvice
public class GlobalExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  private final UploadProperties uploadProperties;

  public GlobalExceptionHandler(UploadProperties uploadProperties) {
    this.uploadProperties = uploadProperties;
  }

  @ExceptionHandler(MaxUploadSizeExceededException.class)
  public ResponseEntity<CvEvaluationResponse> handleMaxSizeException(
      MaxUploadSizeExceededException exc) {

    log.warn("Upload rejected: {}", exc.getMessage());
    return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
        .body(CvEvaluationResponse.error(
            "File size exceeds the maximum allowed limit of " + maxUploadSizeDescription()
                + ". Please upload a smaller file.",
            null));
  }

  @ExceptionHandler(MultipartException.class)
  public ResponseEntity<CvEvaluationResponse> handleMultipartException(MultipartException exc) {

    log.warn("Malformed multipart request: {}", exc.getMessage());
    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
        .body(CvEvaluationResponse.error(
            "Request must be a valid multipart/form-data upload with a 'file' part.", null));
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

    log.warn("Document processing failed: {}", exc.getMessage());
    return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
        .body(CvEvaluationResponse.error(exc.getMessage(), null));
  }

  @ExceptionHandler(LlmServiceException.class)
  public ResponseEntity<CvEvaluationResponse> handleLlmServiceException(
      LlmServiceException exc) {

    log.error("AI extraction failed", exc);
    return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
        .body(CvEvaluationResponse.error(
            "AI field extraction is temporarily unavailable. Please retry later.", null));
  }

  @ExceptionHandler(LlmTimeoutException.class)
  public ResponseEntity<CvEvaluationResponse> handleLlmTimeoutException(
      LlmTimeoutException exc) {

    log.error("AI extraction timed out", exc);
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

    log.error("Unexpected failure while processing request", exc);
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
        .body(CvEvaluationResponse.error(
            "An unexpected error occurred. Please try again later.", null));
  }

  private String maxUploadSizeDescription() {
    long maxFileSize = uploadProperties.getMaxFileSize();
    if (maxFileSize <= 0) {
      return "the configured limit";
    }
    if (maxFileSize % (1024 * 1024) == 0) {
      return (maxFileSize / (1024 * 1024)) + "MB";
    }
    return maxFileSize + " bytes";
  }
}
