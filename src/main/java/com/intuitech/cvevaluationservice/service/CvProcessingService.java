package com.intuitech.cvevaluationservice.service;

import com.intuitech.cvevaluationservice.config.UploadProperties;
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
import java.net.URL;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.xml.sax.ContentHandler;
import org.xml.sax.SAXException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * #TODO Megírni.
 */

@Service
public class CvProcessingService {

  private static final Logger logger = LoggerFactory.getLogger(CvProcessingService.class);

  private final UploadProperties uploadProperties;
  private final ChatClient chatClient;
  private final ExtractedFieldsConverter converter;
  private KnowledgeService knowledgeService;
  private Knowledge validationKnowledge;

  @Value("classpath:prompts/cv_extraction.st")
  private Resource systemPromptResource;

  public CvProcessingService(UploadProperties uploadProperties, ChatClient chatClient, ExtractedFieldsConverter converter) {
    this.uploadProperties = uploadProperties;
    this.chatClient = chatClient;
    this.converter = converter;
  }

  @PostConstruct
  public void initializeValidationRules() {
    try {
      knowledgeService = new KnowledgeService();
      URL rulesetUrl = getClass().getClassLoader().getResource("rules/ValidationRuleset.java");
      if (rulesetUrl == null) {
        throw new RuntimeException("ValidationRuleset.java not found in classpath");
      }
      validationKnowledge = knowledgeService.newKnowledge("JAVA-SOURCE", rulesetUrl);
    } catch (Exception e) {
      throw new RuntimeException("Failed to initialize validation rules", e);
    }
  }

  /** hello. #TODO proper comments
   *
   * @param file hello.
   * @return json
   */

  public CvEvaluationResponse processCv(MultipartFile file) {
    logger.info("Processing CV file: {} (size: {} bytes)", file.getOriginalFilename(), file.getSize());
    
    try {
      validateFile(file);
      logger.debug("File validation passed for: {}", file.getOriginalFilename());
      
      String extractedText = extractText(file);
      logger.debug("Text extraction completed (length: {} characters)", extractedText.length());
      
      ExtractedFields extractedFields = extractFields(extractedText);
      logger.debug("Field extraction completed");
      
      ValidationResult validationResult = validateExtractedFields(extractedFields);
      logger.info("CV processing completed successfully for: {}", file.getOriginalFilename());
      
      return formatResponse(extractedFields, validationResult);

    } catch (Exception e) {
      logger.error("CV processing failed for file: {} - Error: {}", file.getOriginalFilename(), e.getMessage(), e);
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
    logger.info("Starting AI field extraction for CV text (length: {} characters)", text.length());

    try {
      String systemPrompt = systemPromptResource.getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
      String combinedUserPrompt = systemPrompt + "\n\nCV Text to process:\n" + text;

      logger.debug("AI prompt prepared (length: {} characters)", combinedUserPrompt.length());
      
      long startTime = System.currentTimeMillis();
      ExtractedFieldsResponse response = this.chatClient.prompt()
          .user(combinedUserPrompt)
          .call()
          .entity(converter);
      long endTime = System.currentTimeMillis();

      logger.info("AI response received in {} ms", (endTime - startTime));
      
      ExtractedFields fields = response.extractedFields();
      
      logger.info("AI extraction results - Years: {}, Skills count: {}, Languages count: {}, Aspirations count: {}", 
          fields.getYearsOfEmployment(), 
          fields.getSkills() != null ? fields.getSkills().size() : 0,
          fields.getLanguages() != null ? fields.getLanguages().size() : 0,
          fields.getAspirations() != null ? fields.getAspirations().size() : 0);
      
      logger.debug("AI extracted fields details: {}", fields);
      
      return fields;
    } catch (IOException e) {
      logger.error("Failed to load system prompt", e);
      throw new RuntimeException("Failed to load system prompt", e);
    } catch (Exception e) {
      logger.error("AI field extraction failed", e);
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

  private CvEvaluationResponse formatResponse(ExtractedFields extractedFields, ValidationResult validationResult) {
    return CvEvaluationResponse.success("Processing completed with validation", extractedFields, validationResult);
  }
}