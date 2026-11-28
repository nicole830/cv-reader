package com.intuitech.cvevaluationservice.service;

import com.intuitech.cvevaluationservice.converter.ExtractedFieldsConverter;
import com.intuitech.cvevaluationservice.exception.LlmServiceException;
import com.intuitech.cvevaluationservice.model.dto.CvEvaluationResponse;
import com.intuitech.cvevaluationservice.model.dto.ExtractedFields;
import com.intuitech.cvevaluationservice.properties.AiProperties;
import com.intuitech.cvevaluationservice.properties.UploadProperties;
import java.util.List;
import org.evrete.KnowledgeService;
import org.evrete.api.Knowledge;
import com.intuitech.cvevaluationservice.rules.CvValidationRules;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.converter.StructuredOutputConverter;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Exercises the real Tika parsing path with the PDFs in {@code src/test/resources/test-files}.
 * The LLM is stubbed so these tests stay deterministic and offline.
 */
@ExtendWith(MockitoExtension.class)
class CvProcessingServiceIntegrationTest {

  @Mock
  private UploadProperties uploadProperties;
  @Mock
  private AiProperties aiProperties;
  @Mock
  private ChatClient chatClient;
  @Mock
  private ChatClient.ChatClientRequestSpec requestSpec;
  @Mock
  private ChatClient.CallResponseSpec callResponseSpec;
  @Mock
  private ExtractedFieldsConverter converter;
  @Mock
  private Resource systemPromptResource;

  private CvProcessingService service;

  private static KnowledgeService knowledgeService;
  private static Knowledge sharedKnowledge;

  @BeforeAll
  static void initSharedKnowledge() throws Exception {
    knowledgeService = new KnowledgeService();
    sharedKnowledge = knowledgeService.newKnowledge("JAVA-CLASS", CvValidationRules.class);
  }

  @AfterAll
  static void shutdownSharedKnowledge() {
    knowledgeService.shutdown();
  }

  @BeforeEach
  void setUp() throws Exception {
    service = new CvProcessingService(uploadProperties, chatClient, converter,
        knowledgeService, aiProperties);

    setField("validationKnowledge", sharedKnowledge);
    setField("systemPromptResource", systemPromptResource);

    lenient().when(uploadProperties.getAllowedTypes()).thenReturn(List.of("application/pdf"));
    lenient().when(uploadProperties.getAllowedTypesDescription())
        .thenReturn("PDF files are supported");
    lenient().when(uploadProperties.getMaxFileSize()).thenReturn(0L);
    lenient().when(aiProperties.getMaxAttempts()).thenReturn(1);
    lenient().when(systemPromptResource.getContentAsString(any()))
        .thenReturn("Extract CV fields");
  }

  private void setField(String name, Object value) throws Exception {
    java.lang.reflect.Field field = CvProcessingService.class.getDeclaredField(name);
    field.setAccessible(true);
    field.set(service, value);
  }

  @Test
  void processCv_RealPdf_ExtractsTextAndDelimitsItForTheModel() throws Exception {
    ExtractedFields fields = new ExtractedFields();
    fields.setYearsOfEmployment(List.of(2023, 2024));
    fields.setTotalYearsOfEmployment(2.0);
    fields.setSkills(List.of("Java", "Machine Learning"));
    fields.setLanguages(List.of("English", "Hungarian"));
    fields.setAspirations(List.of("GenAI", "Java"));

    when(chatClient.prompt()).thenReturn(requestSpec);
    when(requestSpec.user(anyString())).thenReturn(requestSpec);
    when(requestSpec.call()).thenReturn(callResponseSpec);
    when(callResponseSpec.entity(any(StructuredOutputConverter.class))).thenReturn(fields);

    CvEvaluationResponse response = service.processCv(cvFile("CV-1.pdf"));

    ArgumentCaptor<String> promptCaptor = ArgumentCaptor.forClass(String.class);
    verify(requestSpec).user(promptCaptor.capture());
    String prompt = promptCaptor.getValue();

    // Tika really parsed the PDF: the prompt carries a substantial, delimited body.
    assertTrue(prompt.contains("<cv_text>"), "CV text must be delimited");
    assertTrue(prompt.contains("</cv_text>"), "CV text must be delimited");
    assertTrue(prompt.length() > 500, "extracted CV text looks empty");

    assertEquals(CvEvaluationResponse.STATUS_SUCCESS, response.getStatus());
    assertEquals(4, response.getValidationResult().getValidations().size());
  }

  @Test
  void processCv_RealPdf_ModelFailurePropagatesAsLlmServiceException() throws Exception {
    when(chatClient.prompt()).thenThrow(new RuntimeException("ollama is down"));

    assertThrows(LlmServiceException.class, () -> service.processCv(cvFile("CV-1.pdf")));
  }

  @Test
  void processCv_EmptyPayload_IsRejectedBeforeParsing() {
    MockMultipartFile empty = new MockMultipartFile("file", "cv.pdf", "application/pdf", new byte[0]);

    assertThrows(IllegalArgumentException.class, () -> service.processCv(empty));
    verifyNoInteractions(chatClient);
  }

  private MockMultipartFile cvFile(String name) throws Exception {
    ClassPathResource resource = new ClassPathResource("test-files/" + name);
    assertTrue(resource.exists(), "test resource test-files/" + name + " must exist");
    try (var input = resource.getInputStream()) {
      return new MockMultipartFile("file", name, "application/pdf", input.readAllBytes());
    }
  }
}
