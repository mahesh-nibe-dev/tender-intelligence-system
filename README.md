# Tender Intelligence System (TIS)

---

## 1. Project Overview

The **Tender Intelligence System (TIS)** is a modular monolithic Java 21 and Spring Boot 3 backend application built for pump manufacturers. Its goal is to ingest industrial tender documents (text-based PDFs, Excel spreadsheets, and scanned/image-based PDFs), extract **pump-specific technical requirements** and **bidding conditions**, validate the extracted data, and produce structured JSON with source provenance.

> [!NOTE]
> The official **Analyzer Technologies Challenge 2** specification remains the source of truth for final output JSON schemas, API upload contracts, and evaluation metrics. Unconfirmed Phase 1–2 schema details remain provisional (`TIS-002B`).

---

## 2. Business Problem

Sales Engineers at industrial pump manufacturers regularly receive multi-page RFQs and tender packages across mixed formats (PDFs, `.xlsx`/`.xls` schedules, and scanned vendor documents). Manually reading these tenders to extract pump duty parameters (flow rate, head, pressure, motor power, materials, operating conditions) and commercial bidding rules (eligibility, financial thresholds, certifications, deadlines, mandatory attachments) is slow, error-prone, inconsistent, and difficult to trace back to exact pages or spreadsheet rows. TIS automates this extraction into consistent, auditable JSON.

---

## 3. Technology Stack

### Currently Active (Phase 3–5)
- **Java 21** (compiled with `--release 21`; verified on host Temurin JDK `25.0.4.1`)
- **Spring Boot `3.5.9`** (`spring-boot-starter-parent` BOM)
- **Maven `3.9.9`**
- **Spring Web** (REST APIs, embedded Tomcat, Jackson, SLF4J/Logback)
- **Spring Validation** (Jakarta Bean Validation / Hibernate Validator)
- **Spring Boot Actuator** (operational health & readiness support)
- **Apache PDFBox `3.0.4`** (PDF text extraction, encrypted/corrupted detection, page rendering)
- **Apache POI `5.4.0`** (`poi` & `poi-ooxml` for `.xlsx`/`.xls` parsing with ZipSecureFile defaults preserved)
- **Tesseract CLI Adapter (`OcrService` / `TesseractCliOcrService`)** (externalized executable & `tessdata` configuration; requires host Tesseract installation for live scanned PDF OCR)
- **Spring Boot Test** (`JUnit 5`, `Mockito`, `MockMvc`, `AssertJ`)

### Deferred to Later Phases
- Text/unit normalization (Phase 06), pump & bid condition extraction (Phases 07–08), official Challenge 2 JSON schema lock (Phase 09)

See [Technology Stack](docs/technical/TECHNOLOGY_STACK.md) for full details and rationale.

---

## 4. Current Implementation Status

- **Phase 01 (Requirement Analysis):** Baseline complete with documented assumptions (`TIS-002A`); official Challenge 2 reconciliation (`TIS-002B`) pending specification.
- **Phase 02 (System Architecture):** Provisional modular monolithic architecture complete (`TIS-003`).
- **Phase 03 (Project Initialization & Backend Foundation):** Completed & Verified (`TIS-004`).
- **Phase 04 (Document Upload & Validation):** Completed & Verified (`TIS-005`).
- **Phase 05 (Document Parsing Engine):** **PDF & Excel Verified; OCR Partially Verified (`TIS-006`, `TIS-007` `VERIFIED`; `TIS-008` awaiting host Tesseract for live OCR)** — `POST /api/v1/documents/parse` extracts raw text with `SourceLocation` provenance via PDFBox `3.0.4` and Apache POI `5.4.0`, and abstracts Tesseract CLI OCR safely (`52/52` tests passing).
- **Deferred to Phases 06–12:** Normalization, pump/bid extraction, and official Challenge 2 JSON schema lock.

---

## 5. Project Structure

```text
Tender Intelligence System/
├── pom.xml
├── README.md
├── .gitignore
├── src/
│   ├── main/
│   │   ├── java/com/tis/tenderintelligence/
│   │   │   ├── TenderIntelligenceApplication.java
│   │   │   ├── config/
│   │   │   │   ├── AppProperties.java
│   │   │   │   ├── OcrProperties.java
│   │   │   │   ├── ParsingProperties.java
│   │   │   │   └── UploadProperties.java
│   │   │   ├── controller/
│   │   │   │   ├── DocumentParsingController.java
│   │   │   │   └── DocumentUploadController.java
│   │   │   ├── dto/
│   │   │   │   ├── DocumentParsingResponse.java
│   │   │   │   ├── DocumentUploadResponse.java
│   │   │   │   ├── ErrorResponseDto.java
│   │   │   │   └── HealthResponseDto.java
│   │   │   ├── exception/
│   │   │   │   ├── CorruptedDocumentException.java
│   │   │   │   ├── DocumentParsingException.java
│   │   │   │   ├── EncryptedDocumentException.java
│   │   │   │   ├── ErrorCode.java
│   │   │   │   ├── FileSizeExceededException.java
│   │   │   │   ├── GlobalExceptionHandler.java
│   │   │   │   ├── InvalidFileException.java
│   │   │   │   ├── OcrProcessingException.java
│   │   │   │   ├── OcrUnavailableException.java
│   │   │   │   ├── TisException.java
│   │   │   │   └── UnsupportedFileTypeException.java
│   │   │   ├── health/HealthController.java
│   │   │   ├── model/
│   │   │   │   ├── DocumentFormat.java
│   │   │   │   ├── ParsedDocument.java
│   │   │   │   ├── ParsedPage.java
│   │   │   │   ├── ParsedSheet.java
│   │   │   │   ├── ParsedTextBlock.java
│   │   │   │   ├── ParsingStatus.java
│   │   │   │   └── SourceLocation.java
│   │   │   ├── parser/
│   │   │   │   ├── DocumentParser.java
│   │   │   │   ├── DocumentParserFactory.java
│   │   │   │   ├── ExcelDocumentParser.java
│   │   │   │   └── PdfDocumentParser.java
│   │   │   ├── service/
│   │   │   │   ├── DocumentParsingService.java
│   │   │   │   ├── DocumentUploadService.java
│   │   │   │   ├── HealthService.java
│   │   │   │   ├── OcrService.java
│   │   │   │   └── TesseractCliOcrService.java
│   │   │   └── validation/
│   │   │       ├── FileTypeDetector.java
│   │   │       └── FileValidationService.java
│   │   └── resources/application.yml
│   └── test/java/com/tis/tenderintelligence/
│       ├── TenderIntelligenceApplicationTests.java
│       ├── controller/
│       │   ├── DocumentParsingControllerTest.java
│       │   └── DocumentUploadControllerTest.java
│       ├── exception/GlobalExceptionHandlerTest.java
│       ├── health/HealthControllerTest.java
│       ├── parser/
│       │   ├── DocumentParserFactoryTest.java
│       │   ├── ExcelDocumentParserTest.java
│       │   └── PdfDocumentParserTest.java
│       ├── service/
│       │   ├── DocumentUploadServiceTest.java
│       │   └── TesseractCliOcrServiceTest.java
│       └── validation/
│           ├── FileTypeDetectorTest.java
│           └── FileValidationServiceTest.java
├── docs/
│   ├── architecture/      # System architecture, component design, data flow, API design, error handling
│   └── technical/         # Technology stack & testing strategy
├── project-management/    # Charter, requirements, workflows, I/O spec, acceptance criteria, roadmap, tracker, ADRs, risks, logbook
└── tests/                 # Phase-wise test plans & evidence (phase-01 .. phase-11)
```

---

## 6. Prerequisites

- **JDK 21+** (project compiles to Java 21 bytecode via `--release 21`)
- **Apache Maven 3.9+**

---

## 7. How to Run Locally

Build and run using Maven:

```powershell
mvn clean package
mvn spring-boot:run
```

Or run the packaged executable JAR directly:

```powershell
java -jar target/tender-intelligence-system-0.1.0-SNAPSHOT.jar
```

Optional environment overrides (defaults shown):
- `SERVER_PORT=8080`
- `TIS_APP_NAME=tender-intelligence-system`
- `TIS_UPLOAD_MAX_FILE_SIZE=10MB` / `TIS_UPLOAD_MAX_SIZE_BYTES=10485760` (provisional)
- `TIS_UPLOAD_MAX_REQUEST_SIZE=12MB`
- `TIS_PARSING_TEMP_DIR=${java.io.tmpdir}/tis-parsing`
- `TIS_PARSING_MAX_PDF_PAGES=100`
- `TIS_PARSING_MIN_TEXT_CHARS=20`
- `TIS_OCR_ENABLED=true`, `TIS_OCR_EXECUTABLE=tesseract`, `TIS_OCR_TESSDATA_PATH=` (optional), `TIS_OCR_LANGUAGE=eng`, `TIS_OCR_DPI=200`, `TIS_OCR_TIMEOUT_SECONDS=30`
- `LOG_LEVEL_ROOT=INFO`
- `LOG_LEVEL_APP=INFO`

*(Note: For live OCR on scanned PDFs, install Tesseract OCR and ensure `tesseract` is on `PATH` or set `TIS_OCR_EXECUTABLE` and `TIS_OCR_TESSDATA_PATH`.)*

---

## 8. How to Execute Tests

Run the full automated JUnit 5 / Mockito / MockMvc test suite:

```powershell
mvn clean test
```

Build and package after running tests:

```powershell
mvn clean package
```

---

## 9. API Examples & Validation Behavior

### Health Endpoint
**Request:**
```http
GET http://localhost:8080/api/v1/health
```

**Response (`200 OK`, `application/json`):**
```json
{
  "status": "UP",
  "application": "tender-intelligence-system",
  "timestamp": "2026-12-06T04:29:29.458064400Z"
}
```

### Document Upload Endpoint (Provisional Contract)
- **Supported Baseline Formats:** `.pdf` (`%PDF-`), `.xlsx` (OOXML ZIP containing `[Content_Types].xml` and `xl/workbook.xml`), `.xls` (OLE2 compound file signature).
- **Validation Rules:** Rejects missing (`400`), empty (`400`), blank/path-traversal filenames (`400`), unsupported extensions (`415`), extension/signature or MIME mismatches (`400`), and files over the configurable limit (`413`). Does not parse document contents or write files permanently to disk.
- **Known Limitations:** `.xls` validation verifies the 8-byte OLE2 signature rather than parsing BIFF streams (deferred to Phase 05 Apache POI); exact Challenge 2 endpoint URI and final output JSON schema remain pending (`OQ-01`–`OQ-05`).

**Request (`multipart/form-data`, parameter `file`):**
```powershell
curl.exe -F "file=@tender.pdf;type=application/pdf" http://localhost:8080/api/v1/documents/upload
```

**Response (`200 OK`, `application/json`):**
```json
{
  "status": "SUCCESS",
  "message": "Document uploaded and validated successfully",
  "document": {
    "originalFileName": "tender.pdf",
    "format": "PDF",
    "sizeInBytes": 102400
  }
}
```

### Document Parsing Endpoint (Provisional Contract)
- **Capabilities:** Extracts raw text from digital PDFs (page-by-page), `.xlsx`/`.xls` workbooks (all sheets, strings/numbers/dates/booleans/formulas), and scanned PDF pages via `OcrService` when Tesseract is installed. Preserves `pageNumber` (PDF) or `sheetName`, `rowNumber`, `columnNumber`, and `cellReference` (Excel).
- **OCR Limitation:** Tesseract OCR is not installed on the current development machine; scanned-only PDFs return `503 OCR_ENGINE_UNAVAILABLE` and mixed PDFs return `PARTIAL_SUCCESS` with warnings until Tesseract is available.

**Request (`multipart/form-data`, parameter `file`):**
```powershell
curl.exe -F "file=@tender.pdf;type=application/pdf" http://localhost:8080/api/v1/documents/parse
```

**Response (`200 OK`, `application/json`):**
```json
{
  "documentName": "digital.pdf",
  "documentFormat": "PDF",
  "parsingStatus": "SUCCESS",
  "content": [
    {
      "text": "Pump capacity: 100 m3/hr",
      "source": { "pageNumber": 1 }
    }
  ],
  "warnings": []
}
```

---

## 10. Upcoming Development Phases

- **Phase 06:** Text and Unit Normalization
- **Phase 06:** Text and Unit Normalization
- **Phase 07:** Pump Technical Requirement Extraction
- **Phase 08:** Bidding Condition Extraction
- **Phase 09:** Structured JSON Generation (Challenge 2 schema lock)
- **Phase 10:** End-to-End System Integration
- **Phase 11:** Testing & Quality Assurance
- **Phase 12:** Final Documentation & Release

---

## Key Project Documentation

- [Project Charter](project-management/PROJECT_CHARTER.md)
- [Requirements Specification](project-management/REQUIREMENTS.md)
- [User Workflows](project-management/USER_WORKFLOWS.md)
- [Input & Output Specification](project-management/INPUT_OUTPUT_SPECIFICATION.md)
- [Acceptance Criteria](project-management/ACCEPTANCE_CRITERIA.md)
- [Development Roadmap](project-management/DEVELOPMENT_ROADMAP.md)
- [Task Tracker](project-management/TASK_TRACKER.md)
- [Development Logbook](project-management/DEVELOPMENT_LOGBOOK.md)
- [Decision Log](project-management/DECISION_LOG.md)
- [Risk Register](project-management/RISK_REGISTER.md)
- [Release Checklist](project-management/RELEASE_CHECKLIST.md)
- [System Architecture](docs/architecture/SYSTEM_ARCHITECTURE.md)
- [Component Design](docs/architecture/COMPONENT_DESIGN.md)
- [Data Flow](docs/architecture/DATA_FLOW.md)
- [API Design (Provisional)](docs/architecture/API_DESIGN.md)
- [Error Handling Architecture](docs/architecture/ERROR_HANDLING.md)
- [Technology Stack](docs/technical/TECHNOLOGY_STACK.md)
- [Testing Strategy](docs/technical/TESTING_STRATEGY.md)
