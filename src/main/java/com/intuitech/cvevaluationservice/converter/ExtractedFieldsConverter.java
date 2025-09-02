package com.intuitech.cvevaluationservice.converter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.intuitech.cvevaluationservice.model.dto.ExtractedFieldsResponse;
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
public class ExtractedFieldsConverter implements StructuredOutputConverter<ExtractedFieldsResponse> {
    
    private static final Logger logger = LoggerFactory.getLogger(ExtractedFieldsConverter.class);
    
    private final ObjectMapper objectMapper;
    
    @Value("classpath:prompts/format_specification.st")
    private Resource formatSpecificationResource;
    
    public ExtractedFieldsConverter() {
        this.objectMapper = new ObjectMapper();
    }
    
    @Override
    public ExtractedFieldsResponse convert(@NonNull String text) {
        if (!StringUtils.hasText(text)) {
            throw new IllegalArgumentException("Text cannot be blank");
        }
        
        ExtractedFields extractedFields = parseExtractedFields(text);
        return new ExtractedFieldsResponse(null, extractedFields);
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