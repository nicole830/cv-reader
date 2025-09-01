package com.intuitech.cvevaluationservice.service;

import com.intuitech.cvevaluationservice.config.UploadProperties;
import com.intuitech.cvevaluationservice.model.dto.CvEvaluationResponse;
import java.io.IOException;
import org.apache.tika.exception.TikaException;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.parser.Parser;
import org.apache.tika.sax.BodyContentHandler;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.xml.sax.ContentHandler;
import org.xml.sax.SAXException;

/**
 * #TODO Megírni.
 */

@Service
public class CvProcessingService {

  private final UploadProperties uploadProperties;
  private final OpenAiChatModel chatModel;
  
  @Value("${app.cv.extraction.system-prompt}")
  private String systemPrompt;

  public CvProcessingService(UploadProperties uploadProperties, OpenAiChatModel chatModel) {
    this.uploadProperties = uploadProperties;
    this.chatModel = chatModel;
  }

  /** hello. #TODO proper comments
   *
   * @param file hello.
   * @return json
   */

  public CvEvaluationResponse processCv(MultipartFile file) {
    try {
      validateFile(file);
      String extractedText = extractText(file);
      String extractedFields = extractFields(extractedText);
      return formatResponse(extractedFields);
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
    return handler.toString();
  }

  private String extractFields(String text) {

    SystemMessage systemMessage = new SystemMessage(this.systemPrompt);
    UserMessage userMessage = new UserMessage(text);
    
    Prompt prompt = new Prompt(java.util.List.of(systemMessage, userMessage),
        OpenAiChatOptions.builder().temperature(0.3).build());
    
    ChatResponse response = this.chatModel.call(prompt);
    return response.getResult().getOutput().getText();
  }

  private CvEvaluationResponse formatResponse(String processedText) {
    return CvEvaluationResponse.success("Processing completed: " + processedText);
  }
}