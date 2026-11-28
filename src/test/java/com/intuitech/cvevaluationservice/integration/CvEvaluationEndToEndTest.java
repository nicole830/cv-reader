package com.intuitech.cvevaluationservice.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.intuitech.cvevaluationservice.model.dto.CvEvaluationResponse;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * End-to-end test against a real, locally running Ollama instance.
 *
 * <p>The test is skipped (not silently passed) when Ollama is not reachable, and when it does
 * run it asserts the actual contract: 201, a success status, extracted fields, and one
 * validation entry per business rule.
 */
@SpringBootTest
@AutoConfigureMockMvc
class CvEvaluationEndToEndTest {

  private static final List<String> EXPECTED_VALIDATED_FIELDS =
      List.of("yearsOfEmployment", "skills", "languages", "aspirations");

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private ObjectMapper objectMapper;

  @Value("${spring.ai.openai.chat.options.model}")
  private String model;

  @Test
  void bothCvFiles_AreEvaluatedEndToEnd() throws Exception {
    Assumptions.assumeTrue(isOllamaReachable(),
        "Ollama is not reachable on localhost:11434 - skipping the live end-to-end test");

    evaluate("CV-2.pdf");

    unloadModel();

    evaluate("CV-1.pdf");
  }

  private void evaluate(String filename) throws Exception {
    ClassPathResource pdfResource = new ClassPathResource("test-files/" + filename);
    assertTrue(pdfResource.exists(), "test resource test-files/" + filename + " must exist");

    MockMultipartFile file = new MockMultipartFile("file", filename, "application/pdf",
        pdfResource.getInputStream());

    MvcResult result = mockMvc.perform(multipart("/api/cv/upload")
            .file(file)
            .contentType(MediaType.MULTIPART_FORM_DATA))
        .andExpect(status().isCreated())
        .andExpect(content().contentType(MediaType.APPLICATION_JSON))
        .andReturn();

    CvEvaluationResponse response =
        objectMapper.readValue(result.getResponse().getContentAsString(), CvEvaluationResponse.class);

    assertEquals(CvEvaluationResponse.STATUS_SUCCESS, response.getStatus(),
        "expected a successful evaluation for " + filename + " but got: " + response.getMessage());
    assertEquals(filename, response.getFilename());
    assertNotNull(response.getExtractedFields(), "extracted fields must be present");
    assertNotNull(response.getValidationResult(), "validation result must be present");

    List<String> validatedFields = response.getValidationResult().getValidations().stream()
        .map(validation -> validation.getFieldName())
        .toList();
    assertEquals(EXPECTED_VALIDATED_FIELDS.size(), validatedFields.size(),
        "one validation per business rule is expected, got " + validatedFields);
    assertTrue(validatedFields.containsAll(EXPECTED_VALIDATED_FIELDS),
        "missing validations for " + EXPECTED_VALIDATED_FIELDS + ", got " + validatedFields);
  }

  private boolean isOllamaReachable() {
    try (Socket socket = new Socket()) {
      socket.connect(new InetSocketAddress("localhost", 11434), 1000);
      return true;
    } catch (Exception e) {
      System.out.println("Ollama probe failed: " + e.getMessage());
      return false;
    }
  }

  /** Frees the model from memory between the two runs so a small machine does not OOM. */
  private void unloadModel() {
    try {
      ProcessBuilder pb = new ProcessBuilder("curl", "-s", "-X", "POST",
          "http://localhost:11434/api/generate",
          "-H", "Content-Type: application/json",
          "-d", "{\"model\":\"" + model + "\",\"keep_alive\":0}");
      pb.start().waitFor();
    } catch (Exception e) {
      System.out.println("Could not unload Ollama model: " + e.getMessage());
    }
  }
}
