# CV Evaluation Service

A Spring Boot application for CV (resume) evaluation using AI-powered field extraction and business rule validation.

## Overview

This service processes uploaded CV documents, extracts key information using Large Language Models, and validates the data against specific business criteria for talent assessment.

## Features

- **Document Upload**: REST endpoint supporting PDF, DOC, DOCX, and TXT formats
- **AI-Powered Extraction**: Uses LLM to extract years of employment, skills, languages, and career aspirations
- **Business Rule Validation**: Validates extracted fields against predefined criteria
- **Structured JSON Response**: Returns extracted data with validation results

## Tech Stack

- Java 21
- Spring Boot 3.5.5
- Spring AI with OpenAI client (configured for Ollama)
- Apache Tika for document parsing
- Evrete rules engine for validation
- Gradle build system

## Prerequisites

- Java 21 or higher
- Ollama running locally on port 11434
- DeepSeek R1 model installed in Ollama

### Ollama Setup

1. Install Ollama from https://ollama.ai
2. Pull the required model:
   ```bash
   ollama pull deepseek-r1:7b
   ```
3. Verify Ollama is running:
   ```bash
   curl http://localhost:11434/api/tags
   ```

## Quick Start

1. Clone the repository
2. Build and run the application:
   ```bash
   ./gradlew bootRun
   ```
3. The application will start on port 8080

## API Documentation

### Upload and Evaluate CV

**Endpoint:** `POST /api/cv/upload`

**Content-Type:** `multipart/form-data`

**Parameters:**
- `file` (required): CV document file

**Supported File Types:**
- PDF (application/pdf)
- DOC (application/msword)
- DOCX (application/vnd.openxmlformats-officedocument.wordprocessingml.document)
- TXT (text/plain)

**Response Format:**
```json
{
  "status": "success",
  "message": "Processing completed with validation",
  "filename": "example-cv.pdf",
  "uploaded_at": "2024-01-01T10:00:00",
  "extracted_fields": {
    "yearsOfEmployment": [2023, 2024],
    "skills": ["Java", "Spring", "AI", "Machine Learning"],
    "languages": ["English", "Hungarian"],
    "aspirations": ["GenAI expert", "Java development"]
  },
  "validation_result": {
    "validations": {
      "yearsOfEmployment": {
        "valid": true,
        "message": "Experience within required range (0-2 years)"
      },
      "skills": {
        "valid": true,
        "message": "Required skills (Java and AI/LLM) found"
      },
      "languages": {
        "valid": true,
        "message": "Required languages (Hungarian and English) found"
      },
      "aspirations": {
        "valid": true,
        "message": "Career aspirations align with GenAI and Java expertise"
      }
    }
  }
}
```

## Business Rules

The application validates extracted CV data against these criteria:

### Years of Employment
- **Rule**: Must be between 0 and 2 years
- **Validation**: Counts unique years of employment experience

### Skills
- **Rule**: Must include both Java and AI/LLM technologies
- **Java Keywords**: java, spring, hibernate, maven, gradle
- **AI Keywords**: llm, large language model, ai, machine learning, nlp, genai, gpt, bert

### Languages
- **Rule**: Must include both Hungarian and English
- **Hungarian Keywords**: hungarian, magyar
- **English Keywords**: english

### Career Aspirations
- **Rule**: Must express interest in both GenAI and Java expertise
- **GenAI Keywords**: genai, gen ai, generative ai, ai
- **Java Keywords**: java

## Testing

Run the test suite:
```bash
./gradlew test
```

Test coverage includes:
- Controller layer tests with MockMvc
- Service layer unit tests with Mockito
- Business rule validation tests
- Integration tests for complete workflow

## Development

### Build Commands

```bash
./gradlew build          # Build the project
./gradlew test           # Run tests
./gradlew bootRun        # Run the application
./gradlew clean build    # Clean and build
```

### Application Properties

Key configuration options in `src/main/resources/application.properties`:

```properties
# AI Configuration
spring.ai.openai.base-url=http://localhost:11434
spring.ai.openai.api-key=ollama
spring.ai.openai.chat.options.model=deepseek-r1:7b

# File Upload Limits
spring.servlet.multipart.max-file-size=5MB
spring.servlet.multipart.max-request-size=5MB

# Supported File Types
app.upload.allowed-types=application/pdf,application/msword,application/vnd.openxmlformats-officedocument.wordprocessingml.document,text/plain
```

## Health Check

Application health can be monitored via:
```
GET http://localhost:8080/actuator/health
```

## Example Usage

### cURL Command

```bash
curl -X POST http://localhost:8080/api/cv/upload \
  -H "Content-Type: multipart/form-data" \
  -F "file=@path/to/your/cv.pdf"
```

### Sample CV Requirements

For successful validation, a CV should contain:
- Employment history spanning 0-2 years
- Skills mentioning both Java technologies and AI/ML
- Languages section including both Hungarian and English
- Profile/aspirations section expressing interest in GenAI and Java

## Error Handling

The application provides structured error responses for:
- Invalid file types
- File processing errors
- AI service failures
- Validation rule violations

Example error response:
```json
{
  "status": "error",
  "message": "Invalid file type. PDF, DOC, DOCX, and TXT files are supported",
  "filename": "invalid-file.exe",
  "uploaded_at": "2024-01-01T10:00:00"
}
```