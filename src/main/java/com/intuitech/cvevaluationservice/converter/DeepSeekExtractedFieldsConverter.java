package com.intuitech.cvevaluationservice.converter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.intuitech.cvevaluationservice.model.dto.DeepSeekExtractedFieldsResponse;
import com.intuitech.cvevaluationservice.model.dto.ExtractedFields;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.converter.StructuredOutputConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
public class DeepSeekExtractedFieldsConverter implements StructuredOutputConverter<DeepSeekExtractedFieldsResponse> {
    
    private static final Logger logger = LoggerFactory.getLogger(DeepSeekExtractedFieldsConverter.class);
    private static final String OPENING_THINK_TAG = "<think>";
    private static final String CLOSING_THINK_TAG = "</think>";
    
    private final ObjectMapper objectMapper;
    
    @Value("classpath:prompts/format_specification.st")
    private Resource formatSpecificationResource;
    
    public DeepSeekExtractedFieldsConverter() {
        this.objectMapper = new ObjectMapper();
    }
    
    @Override
    public DeepSeekExtractedFieldsResponse convert(@NonNull String text) {
        if (!StringUtils.hasText(text)) {
            throw new IllegalArgumentException("Text cannot be blank");
        }
        
        int openingThinkTagIndex = text.indexOf(OPENING_THINK_TAG);
        int closingThinkTagIndex = text.indexOf(CLOSING_THINK_TAG);
        
        String chainOfThought = null;
        String answerText = text;
        
        if (openingThinkTagIndex != -1 && closingThinkTagIndex != -1 && closingThinkTagIndex > openingThinkTagIndex) {
            chainOfThought = text.substring(openingThinkTagIndex + OPENING_THINK_TAG.length(), closingThinkTagIndex).trim();
            answerText = text.substring(closingThinkTagIndex + CLOSING_THINK_TAG.length()).trim();
        } else {
            logger.debug("No <think> tags found in the response. Treating entire text as answer.");
        }
        
        ExtractedFields extractedFields = parseExtractedFields(answerText);
        return new DeepSeekExtractedFieldsResponse(chainOfThought, extractedFields);
    }
    
    private ExtractedFields parseExtractedFields(String answerText) {
        try {
            // First try to parse as JSON directly
            return objectMapper.readValue(answerText, ExtractedFields.class);
        } catch (JsonProcessingException e) {
            logger.debug("Failed to parse as direct JSON, trying to extract JSON from text");
            
            // Try to find JSON within the text
            String jsonText = extractJsonFromText(answerText);
            if (jsonText != null) {
                try {
                    return objectMapper.readValue(jsonText, ExtractedFields.class);
                } catch (JsonProcessingException innerE) {
                    logger.error("Failed to parse extracted JSON: {}", jsonText, innerE);
                }
            }
            
            logger.error("Failed to parse ExtractedFields from answer text: {}", answerText, e);
            throw new IllegalArgumentException("Unable to parse ExtractedFields from response", e);
        }
    }
    
    private String extractJsonFromText(String text) {
        // Look for JSON object boundaries
        int startBrace = text.indexOf('{');
        int endBrace = text.lastIndexOf('}');
        
        if (startBrace != -1 && endBrace != -1 && endBrace > startBrace) {
            return text.substring(startBrace, endBrace + 1);
        }
        
        return null;
    }
    
    @Override
    public String getFormat() {
        try {
            return StreamUtils.copyToString(formatSpecificationResource.getInputStream(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            logger.error("Failed to load format_specification.st template", e);
            throw new IllegalStateException("Unable to load format template", e);
        }
    }
}