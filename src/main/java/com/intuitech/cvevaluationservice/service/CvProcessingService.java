package com.intuitech.cvevaluationservice.service;

import com.intuitech.cvevaluationservice.properties.UploadProperties;
import com.intuitech.cvevaluationservice.converter.ExtractedFieldsConverter;
import com.intuitech.cvevaluationservice.model.dto.CvEvaluationResponse;
import com.intuitech.cvevaluationservice.model.dto.ExtractedFields;
import com.intuitech.cvevaluationservice.model.dto.ExtractedFieldsResponse;
import com.intuitech.cvevaluationservice.model.dto.ValidationResult;
import java.io.IOException;
import org.apache.tika.exception.TikaException;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.parser.Parser;
import org.apache.tika.sax.BodyContentHandler;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.evrete.api.Knowledge;
import org.evrete.KnowledgeService;
import jakarta.annotation.PostConstruct;
import com.intuitech.cvevaluationservice.rules.CvValidationRules;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.xml.sax.ContentHandler;
import org.xml.sax.SAXException;

/**
 * Service for processing CV documents through AI-powered analysis and validation.

 * Provides complete CV evaluation workflow including text extraction, AI-based field
 * extraction, and business rule validation. Supports multiple document formats
 * and returns structured results for talent assessment.
 */
@Service
public class CvProcessingService {


  private final UploadProperties uploadProperties;
  private final ChatClient chatClient;
  private final ExtractedFieldsConverter converter;
  private final KnowledgeService knowledgeService;
  private Knowledge validationKnowledge;

  @Value("classpath:prompts/cv_extraction.st")
  private Resource systemPromptResource;

  public CvProcessingService(UploadProperties uploadProperties, ChatClient chatClient, ExtractedFieldsConverter converter, KnowledgeService knowledgeService) {
    this.uploadProperties = uploadProperties;
    this.chatClient = chatClient;
    this.converter = converter;
    this.knowledgeService = knowledgeService;
  }

  @PostConstruct
  public void initializeValidationRules() {
    try {
      validationKnowledge = knowledgeService.newKnowledge("JAVA-CLASS", CvValidationRules.class);
    } catch (Exception e) {
      throw new RuntimeException("Failed to initialize validation rules", e);
    }
  }

  /**
   * Processes a CV document through complete evaluation pipeline.

   * Extracts text from uploaded document, uses AI to identify key fields
   * (years of employment, skills, languages, aspirations), and validates
   * extracted data against predefined business rules.

   * @param file CV document in supported format (PDF, DOC, DOCX, TXT)
   * @return evaluation results including extracted fields and validation outcomes
   * @throws RuntimeException if file validation, text extraction, AI processing, or rule validation fails
   */
  public CvEvaluationResponse processCv(MultipartFile file) {
    try {
      validateFile(file);
      String extractedText = extractText(file);
      ExtractedFields extractedFields = extractFields(extractedText);
      ValidationResult validationResult = validateExtractedFields(extractedFields);
      return formatResponse(extractedFields, validationResult, file.getOriginalFilename());

    } catch (Exception e) {
      return CvEvaluationResponse.error(e.getMessage(), file.getOriginalFilename());
    }
  }

  private void validateFile(MultipartFile file) {
    if (file.isEmpty()) {
      throw new RuntimeException("File is empty");
    }
    if (!uploadProperties.getAllowedTypes().contains(file.getContentType())) {
      throw new RuntimeException("Invalid file type. " + uploadProperties.getAllowedTypesDescription());
    }
  }

  private String extractText(MultipartFile file) throws IOException, TikaException, SAXException {
    Parser parser = new AutoDetectParser();
    ContentHandler handler = new BodyContentHandler();
    Metadata metadata = new Metadata();
    ParseContext context = new ParseContext();

    parser.parse(file.getInputStream(), handler, metadata, context);
    return handler.toString().toLowerCase();
  }

  private ExtractedFields extractFields(String text) {
    try {
      String systemPrompt = systemPromptResource.getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
      String combinedUserPrompt = systemPrompt + "\n\nCV Text to process:\n" + text;
      
      ExtractedFieldsResponse response = this.chatClient.prompt()
          .user(combinedUserPrompt)
          .call()
          .entity(converter);
      
      return response.extractedFields();
    } catch (IOException e) {
      throw new RuntimeException("Failed to load system prompt", e);
    } catch (Exception e) {
      throw new RuntimeException("AI field extraction failed: " + e.getMessage(), e);
    }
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
      result.addValidation("system", false, "Validation system error: " + e.getMessage());
      return result;
    }
  }

  private CvEvaluationResponse formatResponse(ExtractedFields extractedFields, ValidationResult validationResult, String filename) {
    CvEvaluationResponse response = CvEvaluationResponse.success("Processing completed with validation", extractedFields, validationResult);
    response.setFilename(filename);
    return response;
  }
}