package com.intuitech.cvevaluationservice.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.intuitech.cvevaluationservice.model.dto.CvEvaluationResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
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

@SpringBootTest
@AutoConfigureMockMvc
class CvEvaluationEndToEndTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void testBothCVFiles_EndToEnd() throws Exception {
        testCVFile("CV-2.pdf");
        
        // Stop Ollama model between tests to free memory
        System.out.println("\n=== STOPPING OLLAMA MODEL ===");
        try {
            ProcessBuilder pb = new ProcessBuilder("curl", "-X", "POST", "http://localhost:11434/api/generate", 
                "-H", "Content-Type: application/json", 
                "-d", "{\"model\":\"deepseek-r1:7b\",\"keep_alive\":0}");
            Process process = pb.start();
            process.waitFor();
            System.out.println("Ollama model stopped");
        } catch (Exception e) {
            System.out.println("Could not stop Ollama model: " + e.getMessage());
        }
        
        testCVFile("CV-1.pdf");
    }

    private void testCVFile(String filename) throws Exception {
        System.out.println("\n=== TESTING " + filename + " ===");
        
        ClassPathResource pdfResource = new ClassPathResource("test-files/" + filename);
        
        if (!pdfResource.exists()) {
            System.out.println("Skipping " + filename + " - file not found");
            return;
        }

        MockMultipartFile file = new MockMultipartFile(
            "file",
            filename,
            "application/pdf",
            pdfResource.getInputStream()
        );

        MvcResult result = mockMvc.perform(multipart("/api/cv/upload")
                .file(file)
                .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isCreated())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andReturn();

        String responseBody = result.getResponse().getContentAsString();
        CvEvaluationResponse response = objectMapper.readValue(responseBody, CvEvaluationResponse.class);

        // Print results
        System.out.println("Status: " + response.getStatus());
        System.out.println("Message: " + response.getMessage());
        System.out.println("Filename: " + response.getFilename());
        
        if (response.getExtractedFields() != null) {
            System.out.println("Years: " + response.getExtractedFields().getYearsOfEmployment());
            System.out.println("Skills: " + response.getExtractedFields().getSkills());
            System.out.println("Languages: " + response.getExtractedFields().getLanguages());
            System.out.println("Aspirations: " + response.getExtractedFields().getAspirations());
        }
        
        if (response.getValidationResult() != null) {
            System.out.println("Validations:");
            response.getValidationResult().getValidations().forEach(v ->
                System.out.println("  " + v.getFieldName() + ": " + v.isValid() + " - " + v.getMessage())
            );
        }

        // Basic assertions
        assertNotNull(response);
        assertNotNull(response.getStatus());
        assertEquals(filename, response.getFilename());
    }
}