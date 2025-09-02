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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.xml.sax.ContentHandler;
import org.xml.sax.SAXException;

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
      logger.info("Validation rules loaded successfully");
    } catch (Exception e) {
      logger.error("Failed to initialize validation rules", e);
      throw new RuntimeException("Failed to initialize validation rules", e);
    }
  }

  /** hello. #TODO proper comments
   *
   * @param file hello.
   * @return json
   */

  public CvEvaluationResponse processCv(MultipartFile file) {
    try {
      logger.debug("Processing CV file: {}", file.getOriginalFilename());
      validateFile(file);
      String extractedText = extractText(file);
      logger.debug("Extracted text length: {}", extractedText.length());
      ExtractedFields extractedFields = extractFields(extractedText);
      logger.debug("Years of employment found: {}", 
          extractedFields != null && extractedFields.getYearsOfEmployment() != null ? 
          extractedFields.getYearsOfEmployment().size() : 0);
      ValidationResult validationResult = validateExtractedFields(extractedFields);
      return formatResponse(extractedFields, validationResult);

    } catch (Exception e) {
      logger.error("Error processing CV file: {}", file.getOriginalFilename(), e);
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
    logger.debug("Sending text to LLM for field extraction");
    
    try {
      String systemPrompt = systemPromptResource.getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
      String combinedUserPrompt = systemPrompt + "\n\nCV Text to process:\n" + text;
      
      ExtractedFieldsResponse response = this.chatClient.prompt()
          .user(combinedUserPrompt)
          .call()
          .entity(converter);

      logger.debug("LLM response received, extracting fields");
      ExtractedFields fields = response.extractedFields();
      if (fields != null && fields.getYearsOfEmployment() != null) {
        logger.debug("Found {} years of employment", fields.getYearsOfEmployment().size());
      } else {
        logger.warn("No years of employment found in response");
      }
      return fields;
    } catch (IOException e) {
      logger.error("Error reading system prompt", e);
      throw new RuntimeException("Failed to load system prompt", e);
    }
  }


  private ValidationResult validateExtractedFields(ExtractedFields fields) {
    logger.debug("Starting validation of extracted fields");
    ValidationResult result = new ValidationResult();
    
    try {
      validationKnowledge
          .newStatelessSession()
          .insert(fields, result)
          .fire();
      
      logger.debug("Validation completed. Overall valid: {}", result.isOverallValid());
      return result;
    } catch (Exception e) {
      logger.error("Error during validation", e);
      result.addValidation("system", false, "Validation system error: " + e.getMessage());
      return result;
    }
  }

  private CvEvaluationResponse formatResponse(ExtractedFields extractedFields, ValidationResult validationResult) {
    return CvEvaluationResponse.success("Processing completed with validation", extractedFields, validationResult);
  }
}