package com.intuitech.cvevaluationservice.controller;

import com.intuitech.cvevaluationservice.model.dto.CvEvaluationResponse;
import com.intuitech.cvevaluationservice.model.dto.ExtractedFields;
import com.intuitech.cvevaluationservice.model.dto.ValidationResult;
import com.intuitech.cvevaluationservice.service.CvProcessingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CvEvaluationControllerTest {

    @Mock
    private CvProcessingService cvProcessingService;

    @Mock
    private MultipartFile file;

    @InjectMocks
    private CvEvaluationController controller;

    private CvEvaluationResponse mockResponse;

    @BeforeEach
    void setUp() {
        ExtractedFields fields = new ExtractedFields();
        fields.setYearsOfEmployment(Arrays.asList(2023, 2024));
        fields.setSkills(Arrays.asList("Java", "Spring", "AI"));
        fields.setLanguages(Arrays.asList("English", "Hungarian"));
        fields.setAspirations(Arrays.asList("GenAI expert", "Java expert"));

        ValidationResult validation = new ValidationResult();
        validation.addValidation("skills", true, "Required skills found");

        mockResponse = CvEvaluationResponse.success("Processing completed", fields, validation);
    }

    @Test
    void uploadAndEvaluateCv_ValidFile_ReturnsCreated() {
        when(file.isEmpty()).thenReturn(false);
        when(cvProcessingService.processCv(any())).thenReturn(mockResponse);

        ResponseEntity<CvEvaluationResponse> response = controller.uploadAndEvaluateCv(file);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals("success", response.getBody().getStatus());
        verify(cvProcessingService).processCv(file);
    }

    @Test
    void uploadAndEvaluateCv_EmptyFile_ThrowsException() {
        when(file.isEmpty()).thenReturn(true);

        assertThrows(IllegalArgumentException.class, 
            () -> controller.uploadAndEvaluateCv(file));
        
        verify(cvProcessingService, never()).processCv(any());
    }

    @Test
    void uploadAndEvaluateCv_NullFile_ThrowsException() {
        assertThrows(IllegalArgumentException.class, 
            () -> controller.uploadAndEvaluateCv(null));
        
        verify(cvProcessingService, never()).processCv(any());
    }
}