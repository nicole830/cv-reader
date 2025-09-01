package com.intuitech.cvevaluationservice.service;

import com.intuitech.cvevaluationservice.config.UploadProperties;
import com.intuitech.cvevaluationservice.converter.DeepSeekExtractedFieldsConverter;
import com.intuitech.cvevaluationservice.model.dto.CvEvaluationResponse;
import com.intuitech.cvevaluationservice.model.dto.DeepSeekExtractedFieldsResponse;
import com.intuitech.cvevaluationservice.model.dto.ExtractedFields;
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
  private final DeepSeekExtractedFieldsConverter converter;
  
  @Value("classpath:prompts/cv_extraction.st")
  private Resource systemPromptResource;

  public CvProcessingService(UploadProperties uploadProperties, ChatClient chatClient, DeepSeekExtractedFieldsConverter converter) {
    this.uploadProperties = uploadProperties;
    this.chatClient = chatClient;
    this.converter = converter;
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
      logger.debug("Work experience entries found: {}", 
          extractedFields != null && extractedFields.getWorkExperience() != null ? 
          extractedFields.getWorkExperience().size() : 0);
      return formatResponse(extractedFields);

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
      
      DeepSeekExtractedFieldsResponse response = this.chatClient.prompt()
          .user(combinedUserPrompt)
          .call()
          .entity(converter);

      logger.debug("LLM response received, extracting fields");
      ExtractedFields fields = response.extractedFields();
      if (fields != null && fields.getWorkExperience() != null) {
        logger.debug("Found {} work experience entries", fields.getWorkExperience().size());
      } else {
        logger.warn("No work experience found in response");
      }
      return fields;
    } catch (IOException e) {
      logger.error("Error reading system prompt", e);
      throw new RuntimeException("Failed to load system prompt", e);
    }
  }

  // Simplified extractFields implementation - commented out to test structured extraction
  // private String extractFields(String text) {
  //   return this.chatClient.prompt()
  //       .system(systemPromptResource)
  //       .user(text)
  //       .call()
  //       .content();
  // }

  private CvEvaluationResponse formatResponse(ExtractedFields extractedFields) {
    return CvEvaluationResponse.success("Processing completed - Raw LLM Response", extractedFields);
  }
}