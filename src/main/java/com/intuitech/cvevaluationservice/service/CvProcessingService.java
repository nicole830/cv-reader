package com.intuitech.cvevaluationservice.service;

import com.intuitech.cvevaluationservice.converter.ExtractedFieldsConverter;
import com.intuitech.cvevaluationservice.exception.FileProcessingException;
import com.intuitech.cvevaluationservice.exception.LlmServiceException;
import com.intuitech.cvevaluationservice.exception.LlmTimeoutException;
import com.intuitech.cvevaluationservice.exception.UnsupportedFileTypeException;
import com.intuitech.cvevaluationservice.model.dto.CvEvaluationResponse;
import com.intuitech.cvevaluationservice.model.dto.ExtractedFields;
import com.intuitech.cvevaluationservice.model.dto.ValidationResult;
import com.intuitech.cvevaluationservice.properties.AiProperties;
import com.intuitech.cvevaluationservice.properties.UploadProperties;
import com.intuitech.cvevaluationservice.rules.CvValidationRules;
import jakarta.annotation.PostConstruct;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.TimeoutException;
import org.apache.tika.Tika;
import org.apache.tika.exception.TikaException;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.parser.Parser;
import org.apache.tika.sax.BodyContentHandler;
import org.evrete.api.Knowledge;
import org.evrete.KnowledgeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.xml.sax.ContentHandler;
import org.xml.sax.SAXException;

/**
 * Service for processing CV documents through AI-powered analysis and validation.
 *
 * <p>Provides complete CV evaluation workflow including text extraction, AI-based field
 * extraction, and business rule validation. Supports multiple document formats
 * and returns structured results for talent assessment.
 *
 * <p>Failure mode: this service never converts failures into a success response. It throws
 * domain exceptions ({@link UnsupportedFileTypeException}, {@link FileProcessingException},
 * {@link LlmServiceException}, {@link IllegalArgumentException}, {@link TimeoutException})
 * which are mapped to HTTP status codes by the global exception handler.
 */
@Service
public class CvProcessingService {

  private static final Logger log = LoggerFactory.getLogger(CvProcessingService.class);

  /** Upper bound for the characters kept from a parsed document (OOM guard). */
  private static final int MAX_EXTRACTED_CHARS = 200_000;

  /** Upper bound for the characters sent to the LLM (context window guard). */
  private static final int MAX_PROMPT_TEXT_CHARS = 20_000;

  private static final String CV_TEXT_OPEN = "<cv_text>";
  private static final String CV_TEXT_CLOSE = "</cv_text>";

  /** Tika parsers are thread-safe and expensive to build, so a single instance is reused. */
  private final Parser parser = new AutoDetectParser();
  private final Tika tika = new Tika();

  private final UploadProperties uploadProperties;
  private final ChatClient chatClient;
  private final ExtractedFieldsConverter converter;
  private final KnowledgeService knowledgeService;
  private final AiProperties aiProperties;

  private Knowledge validationKnowledge;

  @Value("classpath:prompts/cv_extraction.st")
  private Resource systemPromptResource;

  public CvProcessingService(UploadProperties uploadProperties, ChatClient chatClient,
      ExtractedFieldsConverter converter, KnowledgeService knowledgeService,
      AiProperties aiProperties) {
    this.uploadProperties = uploadProperties;
    this.chatClient = chatClient;
    this.converter = converter;
    this.knowledgeService = knowledgeService;
    this.aiProperties = aiProperties;
  }

  @PostConstruct
  public void initializeValidationRules() {
    try {
      validationKnowledge = knowledgeService.newKnowledge("JAVA-CLASS", CvValidationRules.class);
    } catch (Exception e) {
      throw new IllegalStateException("Failed to initialize validation rules", e);
    }
  }

  /**
   * Processes a CV document through the complete evaluation pipeline.
   *
   * @param file CV document in supported format (PDF, DOC, DOCX, TXT)
   * @return evaluation results including extracted fields and validation outcomes
   * @throws IllegalArgumentException if the file is missing, empty or too large
   * @throws UnsupportedFileTypeException if the detected content type is not supported
   * @throws FileProcessingException if the document cannot be parsed
   * @throws LlmServiceException if the AI extraction fails or returns unusable output
   * @throws LlmTimeoutException if the AI service times out
   */
  public CvEvaluationResponse processCv(MultipartFile file) {
    byte[] content = readContent(file);
    validate(content, file.getOriginalFilename());

    String extractedText = extractText(content);
    ExtractedFields extractedFields = extractFields(extractedText);
    ValidationResult validationResult = validateExtractedFields(extractedFields);
    return formatResponse(extractedFields, validationResult, file.getOriginalFilename());
  }

  private byte[] readContent(MultipartFile file) {
    if (file == null) {
      throw new IllegalArgumentException("File cannot be null or empty");
    }
    try {
      return file.getBytes();
    } catch (IOException e) {
      throw new FileProcessingException("Unable to read the uploaded file", e);
    }
  }

  /**
   * Validates size and real content type. The client-supplied Content-Type is not trusted:
   * the media type is detected from the bytes so a renamed binary cannot slip through.
   */
  private void validate(byte[] content, String filename) {
    if (content.length == 0) {
      throw new IllegalArgumentException("File is empty");
    }

    long maxFileSize = uploadProperties.getMaxFileSize();
    if (maxFileSize > 0 && content.length > maxFileSize) {
      throw new IllegalArgumentException(
          "File size exceeds the maximum allowed limit of " + humanReadableSize(maxFileSize));
    }

    String detectedType = tika.detect(content, filename);
    if (!isAllowedType(detectedType)) {
      throw new UnsupportedFileTypeException(
          "Invalid file type (" + detectedType + "). "
              + uploadProperties.getAllowedTypesDescription());
    }
  }

  private boolean isAllowedType(String detectedType) {
    String normalized = normalizeMediaType(detectedType);
    for (String allowed : uploadProperties.getAllowedTypes()) {
      if (normalized.equals(normalizeMediaType(allowed))) {
        return true;
      }
    }
    return false;
  }

  private String normalizeMediaType(String mediaType) {
    if (mediaType == null) {
      return "";
    }
    int semicolon = mediaType.indexOf(';');
    String value = semicolon >= 0 ? mediaType.substring(0, semicolon) : mediaType;
    return value.trim().toLowerCase(Locale.ROOT);
  }

  private String humanReadableSize(long bytes) {
    if (bytes % (1024 * 1024) == 0) {
      return (bytes / (1024 * 1024)) + "MB";
    }
    if (bytes % 1024 == 0) {
      return (bytes / 1024) + "KB";
    }
    return bytes + " bytes";
  }

  private String extractText(byte[] content) {
    try (InputStream input = new ByteArrayInputStream(content)) {
      ContentHandler handler = new BodyContentHandler(MAX_EXTRACTED_CHARS);
      parser.parse(input, handler, new Metadata(), new ParseContext());

      String text = handler.toString();
      if (!StringUtils.hasText(text)) {
        throw new FileProcessingException(
            "No readable text found in the document. Scanned or image-only files are not supported.");
      }
      return text;
    } catch (IOException | SAXException | TikaException e) {
      throw new FileProcessingException("Unable to extract text from the uploaded document", e);
    }
  }

  private ExtractedFields extractFields(String text) {
    String promptText = truncate(text);

    String systemPrompt;
    try {
      systemPrompt = systemPromptResource.getContentAsString(StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new IllegalStateException("Failed to load system prompt", e);
    }

    // The CV is untrusted data: it is explicitly delimited so instructions inside it are inert.
    String userPrompt = systemPrompt
        + "\n\n" + CV_TEXT_OPEN + "\n" + promptText + "\n" + CV_TEXT_CLOSE + "\n";

    ExtractedFields fields = callModelWithRetry(userPrompt);
    if (fields == null) {
      throw new LlmServiceException("AI returned no usable structured output");
    }
    return fields;
  }

  private String truncate(String text) {
    if (text.length() <= MAX_PROMPT_TEXT_CHARS) {
      return text;
    }
    log.warn("CV text truncated from {} to {} characters before AI extraction",
        text.length(), MAX_PROMPT_TEXT_CHARS);
    return text.substring(0, MAX_PROMPT_TEXT_CHARS);
  }

  private ExtractedFields callModelWithRetry(String userPrompt) {
    int maxAttempts = Math.max(1, aiProperties.getMaxAttempts());
    Exception lastFailure = null;

    for (int attempt = 1; attempt <= maxAttempts; attempt++) {
      try {
        return chatClient.prompt()
            .user(userPrompt)
            .call()
            .entity(converter);
      } catch (Exception e) {
        lastFailure = e;
        log.warn("AI field extraction attempt {}/{} failed: {}", attempt, maxAttempts,
            e.getMessage());

        if (attempt == maxAttempts) {
          break;
        }
        if (!sleepBeforeRetry()) {
          break;
        }
      }
    }

    if (isTimeout(lastFailure)) {
      throw new LlmTimeoutException("AI service timed out while extracting CV fields", lastFailure);
    }
    throw new LlmServiceException("AI field extraction failed", lastFailure);
  }

  private boolean sleepBeforeRetry() {
    long backoffMillis = Math.max(0, aiProperties.getRetryBackoffMillis());
    if (backoffMillis == 0) {
      return true;
    }
    try {
      Thread.sleep(backoffMillis);
      return true;
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      return false;
    }
  }

  private boolean isTimeout(Throwable failure) {
    Throwable cause = failure;
    while (cause != null) {
      if (cause instanceof TimeoutException || cause instanceof SocketTimeoutException) {
        return true;
      }
      cause = cause.getCause();
    }
    return false;
  }

  private ValidationResult validateExtractedFields(ExtractedFields fields) {
    ValidationResult result = new ValidationResult();

    try {
      validationKnowledge
          .newStatelessSession()
          .insert(fields, result)
          .fire();

      return result;
    } catch (Exception e) {
      log.error("Rule engine failed to validate extracted fields", e);
      result.addValidation("system", false, "Validation system error. Please retry later.");
      return result;
    }
  }

  private CvEvaluationResponse formatResponse(ExtractedFields extractedFields,
      ValidationResult validationResult, String filename) {
    CvEvaluationResponse response = CvEvaluationResponse.success(
        "Processing completed with validation", extractedFields, validationResult);
    response.setFilename(filename);
    return response;
  }
}
