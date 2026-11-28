package com.intuitech.cvevaluationservice.converter;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.json.JsonReadFeature;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.intuitech.cvevaluationservice.model.dto.ExtractedFields;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.ai.converter.StructuredOutputConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;
import org.springframework.util.StringUtils;

/**
 * Converts the raw LLM answer into {@link ExtractedFields}.
 *
 * <p>LLM answers are not guaranteed to be clean JSON: they may be wrapped in prose or markdown
 * fences, contain trailing commas, single quotes, or extra keys such as a chain-of-thought
 * field. Deserialization is therefore deliberately lenient - unknown keys are ignored instead
 * of failing the whole request.
 */
@Component
public class ExtractedFieldsConverter implements StructuredOutputConverter<ExtractedFields> {

  private final ObjectMapper objectMapper;
  private volatile String cachedFormat;

  @Value("classpath:prompts/format_specification.st")
  private Resource formatSpecificationResource;

  public ExtractedFieldsConverter(ObjectMapper objectMapper) {
    // Copy the application mapper so the Spring-wide configuration is preserved, then relax
    // only what is needed to tolerate real LLM output.
    this.objectMapper = objectMapper.copy()
        .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
        .configure(DeserializationFeature.ACCEPT_SINGLE_VALUE_AS_ARRAY, true);
    this.objectMapper.getFactory()
        .configure(JsonReadFeature.ALLOW_TRAILING_COMMA.mappedFeature(), true);
    this.objectMapper.getFactory()
        .configure(JsonReadFeature.ALLOW_SINGLE_QUOTES.mappedFeature(), true);
    this.objectMapper.getFactory()
        .configure(JsonParser.Feature.ALLOW_UNQUOTED_FIELD_NAMES, true);
  }

  @Override
  public ExtractedFields convert(@NonNull String text) {
    if (!StringUtils.hasText(text)) {
      throw new IllegalArgumentException("Text cannot be blank");
    }
    return parseExtractedFields(text);
  }

  private ExtractedFields parseExtractedFields(String answerText) {
    String candidate = stripCodeFences(answerText);

    IllegalArgumentException firstFailure;
    try {
      return objectMapper.readValue(candidate, ExtractedFields.class);
    } catch (IOException e) {
      firstFailure = new IllegalArgumentException("Unable to parse ExtractedFields from response", e);
    }

    String jsonObject = extractJsonObject(candidate);
    if (jsonObject != null) {
      try {
        return objectMapper.readValue(jsonObject, ExtractedFields.class);
      } catch (IOException ignored) {
        // fall through to the original failure, which carries the full response context
      }
    }

    throw firstFailure;
  }

  /** Removes ```json / ``` fences that models like to wrap JSON in. */
  private String stripCodeFences(String text) {
    String trimmed = text.trim();
    if (!trimmed.startsWith("```")) {
      return trimmed;
    }
    int firstLineBreak = trimmed.indexOf('\n');
    if (firstLineBreak < 0) {
      return trimmed;
    }
    String body = trimmed.substring(firstLineBreak + 1);
    int closingFence = body.lastIndexOf("```");
    return (closingFence >= 0 ? body.substring(0, closingFence) : body).trim();
  }

  /**
   * Finds the first balanced JSON object in the text, ignoring braces that appear inside
   * string literals. Returns {@code null} when no complete object is present.
   */
  private String extractJsonObject(String text) {
    int start = text.indexOf('{');
    if (start < 0) {
      return null;
    }

    int depth = 0;
    boolean inString = false;
    boolean escaped = false;

    for (int i = start; i < text.length(); i++) {
      char current = text.charAt(i);
      if (inString) {
        if (escaped) {
          escaped = false;
        } else if (current == '\\') {
          escaped = true;
        } else if (current == '"') {
          inString = false;
        }
        continue;
      }

      if (current == '"') {
        inString = true;
      } else if (current == '{') {
        depth++;
      } else if (current == '}') {
        depth--;
        if (depth == 0) {
          return text.substring(start, i + 1);
        }
      }
    }

    return null;
  }

  @Override
  public String getFormat() {
    String format = cachedFormat;
    if (format == null) {
      try {
        format = StreamUtils.copyToString(
            formatSpecificationResource.getInputStream(), StandardCharsets.UTF_8);
        cachedFormat = format;
      } catch (IOException e) {
        throw new IllegalStateException("Unable to load format template", e);
      }
    }
    return format;
  }
}
