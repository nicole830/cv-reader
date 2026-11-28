package com.intuitech.cvevaluationservice.exception;

/**
 * Thrown when the AI service does not answer within the configured read timeout.
 * Unchecked so it can travel through the orchestration layer without polluting signatures.
 */
public class LlmTimeoutException extends RuntimeException {

  public LlmTimeoutException(String message) {
    super(message);
  }

  public LlmTimeoutException(String message, Throwable cause) {
    super(message, cause);
  }
}
