package com.intuitech.cvevaluationservice.service;

import com.intuitech.cvevaluationservice.converter.ExtractedFieldsConverter;
import com.intuitech.cvevaluationservice.exception.LlmServiceException;
import com.intuitech.cvevaluationservice.exception.LlmTimeoutException;
import com.intuitech.cvevaluationservice.exception.UnsupportedFileTypeException;
import com.intuitech.cvevaluationservice.model.dto.CvEvaluationResponse;
import com.intuitech.cvevaluationservice.model.dto.ExtractedFields;
import com.intuitech.cvevaluationservice.properties.AiProperties;
import com.intuitech.cvevaluationservice.properties.UploadProperties;
import java.net.SocketTimeoutException;
import java.util.List;
import org.evrete.KnowledgeService;
import org.evrete.api.Knowledge;
import com.intuitech.cvevaluationservice.rules.CvValidationRules;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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

@ExtendWith(MockitoExtension.class)
class CvProcessingServiceTest {

  private static final String PDF_TYPE = "application/pdf";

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
    // Real rule engine: assertions about validations must exercise the actual Evrete rules.
    service = new CvProcessingService(uploadProperties, chatClient, converter,
        knowledgeService, aiProperties);

    setField("validationKnowledge", sharedKnowledge);
    setField("systemPromptResource", systemPromptResource);

    lenient().when(uploadProperties.getAllowedTypes()).thenReturn(List.of(PDF_TYPE));
    lenient().when(uploadProperties.getAllowedTypesDescription())
        .thenReturn("PDF files are supported");
    lenient().when(uploadProperties.getMaxFileSize()).thenReturn(0L);
    lenient().when(aiProperties.getMaxAttempts()).thenReturn(1);
    lenient().when(systemPromptResource.getContentAsString(any()))
        .thenReturn("Extract CV fields into JSON");
  }

  private void setField(String name, Object value) throws Exception {
    java.lang.reflect.Field field = CvProcessingService.class.getDeclaredField(name);
    field.setAccessible(true);
    field.set(service, value);
  }

  private void stubSuccessfulModelCall(ExtractedFields fields) {
    when(chatClient.prompt()).thenReturn(requestSpec);
    when(requestSpec.user(anyString())).thenReturn(requestSpec);
    when(requestSpec.call()).thenReturn(callResponseSpec);
    when(callResponseSpec.entity(any(StructuredOutputConverter.class))).thenReturn(fields);
  }

  @Test
  void processCv_ValidFile_ReturnsSuccessWithValidation() throws Exception {
    ExtractedFields fields = new ExtractedFields();
    fields.setYearsOfEmployment(List.of(2023, 2024));
    fields.setTotalYearsOfEmployment(2.0);
    fields.setSkills(List.of("Java", "Spring", "Machine Learning"));
    fields.setLanguages(List.of("English", "Hungarian"));
    fields.setAspirations(List.of("GenAI", "Java"));

    stubSuccessfulModelCall(fields);

    MockMultipartFile file = new MockMultipartFile("file", "cv.pdf", PDF_TYPE, validPdfBytes());

    CvEvaluationResponse response = service.processCv(file);

    assertEquals(CvEvaluationResponse.STATUS_SUCCESS, response.getStatus());
    assertNotNull(response.getExtractedFields());
    assertNotNull(response.getValidationResult());
    assertEquals(4, response.getValidationResult().getValidations().size());
    assertTrue(response.getValidationResult().isOverallValid());
    assertEquals("cv.pdf", response.getFilename());
  }

  @Test
  void processCv_EmptyFile_ThrowsIllegalArgument() {
    MockMultipartFile file = new MockMultipartFile("file", "cv.pdf", PDF_TYPE, new byte[0]);

    IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
        () -> service.processCv(file));

    assertTrue(exception.getMessage().contains("File is empty"));
  }

  @Test
  void processCv_FileOverLimit_ThrowsIllegalArgument() {
    when(uploadProperties.getMaxFileSize()).thenReturn(10L);

    MockMultipartFile file = new MockMultipartFile(
        "file", "cv.pdf", PDF_TYPE, "%PDF-1.4 more than ten bytes".getBytes());

    IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
        () -> service.processCv(file));

    assertTrue(exception.getMessage().contains("maximum allowed limit"));
  }

  @Test
  void processCv_DetectedTypeNotAllowed_ThrowsUnsupportedFileType() {
    MockMultipartFile file = new MockMultipartFile(
        "file", "cv.txt", "text/plain", "plain text".getBytes());

    UnsupportedFileTypeException exception = assertThrows(UnsupportedFileTypeException.class,
        () -> service.processCv(file));

    assertTrue(exception.getMessage().contains("Invalid file type"));
    verifyNoInteractions(chatClient);
  }

  @Test
  void processCv_ClientContentTypeIsIgnored_DetectionWins() {
    // Declared as PDF but actually plain text -> detection rejects it instead of trusting the client.
    MockMultipartFile file = new MockMultipartFile(
        "file", "cv.pdf", PDF_TYPE, "this is not a pdf".getBytes());

    assertThrows(UnsupportedFileTypeException.class, () -> service.processCv(file));
  }

  @Test
  void processCv_ModelFailure_ThrowsLlmServiceException() throws Exception {
    when(chatClient.prompt()).thenThrow(new RuntimeException("connection refused"));

    MockMultipartFile file = new MockMultipartFile("file", "cv.pdf", PDF_TYPE, validPdfBytes());

    LlmServiceException exception = assertThrows(LlmServiceException.class,
        () -> service.processCv(file));

    assertEquals("AI field extraction failed", exception.getMessage());
  }

  @Test
  void processCv_ModelTimeout_ThrowsLlmTimeoutException() throws Exception {
    when(chatClient.prompt())
        .thenThrow(new RuntimeException(new SocketTimeoutException("read timed out")));

    MockMultipartFile file = new MockMultipartFile("file", "cv.pdf", PDF_TYPE, validPdfBytes());

    assertThrows(LlmTimeoutException.class, () -> service.processCv(file));
  }

  private byte[] validPdfBytes() throws Exception {
    ClassPathResource resource = new ClassPathResource("test-files/CV-1.pdf");
    assertTrue(resource.exists(), "test resource test-files/CV-1.pdf must exist");
    try (var input = resource.getInputStream()) {
      return input.readAllBytes();
    }
  }
}
