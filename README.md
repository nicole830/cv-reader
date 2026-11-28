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
- Any chat model available in Ollama. `spring.ai.openai.chat.options.model` in
  `application.properties` selects it (the local default is `qwen2.5:1.5b`).

### Ollama Setup

1. Install Ollama from https://ollama.ai
2. Pull the model you configured:
   ```bash
   ollama pull qwen2.5:1.5b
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

The OpenAPI description is generated from the controllers by springdoc at runtime:
`http://localhost:8080/api-docs` (Swagger UI at `/swagger-ui.html`). There is no hand-maintained
`openapi.yaml` anymore, so the spec cannot drift from the code.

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
  "success": true,
  "status": "success",
  "message": "Processing completed with validation",
  "filename": "example-cv.pdf",
  "uploaded_at": "2024-01-01T10:00:00",
  "extracted_fields": {
    "years_of_employment": [2023, 2024],
    "total_years_of_employment": 2.0,
    "skills": ["Java", "Spring", "AI", "Machine Learning"],
    "languages": ["English", "Hungarian"],
    "aspirations": ["GenAI expert", "Java development"]
  },
  "validation_result": {
    "validations": [
      {"field_name": "yearsOfEmployment", "is_valid": true, "message": "Experience within required range (0-2 years): 2"},
      {"field_name": "skills", "is_valid": true, "message": "Required skills (Java and AI/LLM) found"},
      {"field_name": "languages", "is_valid": true, "message": "Required languages (Hungarian and English) found"},
      {"field_name": "aspirations", "is_valid": true, "message": "Career aspirations align with GenAI and Java expertise"}
    ],
    "overall_valid": true
  }
}
```

The endpoint returns **201 Created** on success. Field keys are `snake_case` (see `@JsonProperty` on the DTOs), while `field_name` values keep the Java property names used by the rules.

## Business Rules

The application validates extracted CV data against these criteria:

### Years of Employment
- **Rule**: Must be between 0 and 2 years
- **Validation**: Uses `total_years_of_employment` reported by the model (overlaps merged, gaps
  ignored). When the model omits it, the calendar years covered by `years_of_employment`
  (`max - min + 1`) are used as a fallback and the message says so.

### Skills
- **Rule**: Must include both Java and AI/LLM technologies
- **Java Keywords**: java, spring, hibernate, maven, gradle
- **AI Keywords**: llm, large language model, ai, machine learning, nlp, genai, gpt, bert, artificial intelligence
- **Matching**: whole-word only, so `javascript` is not Java and `email` is not AI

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
- Controller tests (Mockito, direct call): `201` on success, missing/empty file guard
- Service tests against a real Evrete ruleset: happy path, size/type rejection, model failure (`503`), timeout (`504`)
- Document-parsing integration tests using the PDFs in `src/test/resources/test-files` (real Tika, stubbed LLM)
- Rule-engine tests: word-boundary keyword matching, missing-field branches, years fallback
- A live end-to-end test against the local Ollama instance; it is skipped (not failed) when
  `localhost:11434` is unreachable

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
spring.ai.openai.chat.options.model=qwen2.5:1.5b
spring.ai.openai.connect-timeout-seconds=5
spring.ai.openai.read-timeout-seconds=120
spring.ai.openai.max-attempts=2

# File Upload Limits
spring.servlet.multipart.max-file-size=5MB
spring.servlet.multipart.max-request-size=5MB
app.upload.max-file-size=5242880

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

Failures are returned as domain exceptions mapped by the global exception handler, never as a
`201` body:

| Status | Cause |
|---|---|
| 400 | missing/empty `file` part, empty file, file over the configured limit, malformed multipart |
| 415 | detected content type is not in the allowed list |
| 422 | the document cannot be parsed, or contains no readable text |
| 503 | the AI service is unavailable or returned no usable structured output |
| 504 | the AI service timed out |
| 500 | anything unexpected (details are logged only, never returned) |

Example error response:
```json
{
  "status": "error",
  "message": "Invalid file type (application/x-msdownload). PDF, DOC, DOCX, and TXT files are supported",
  "filename": null,
  "uploaded_at": "2024-01-01T10:00:00"
}
```