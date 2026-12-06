# Tender Intelligence System (TIS)

**Schema Contract:** `provisional-1.0` (pending official Challenge 2 specification freeze — `TIS-002B`)

**Primary Endpoint:** `POST /api/v1/tenders/analyze` (`multipart/form-data`, field `file`)

---

## A. Project Overview

The **Tender Intelligence System (TIS)** is a deterministic, modular monolithic Java 21 / Spring Boot backend service designed for industrial pump manufacturers. It ingests multi-format tender documents, validates file integrity and container signatures, parses text and tabular sheets (with optional Tesseract CLI OCR delegation for scanned PDFs), normalizes text and unit labels without altering raw numerical precision, extracts pump-specific technical requirements and categorized commercial/contractual bidding conditions with source provenance, and emits a Jakarta-validated JSON response.

### What the System Extracts
- **Pump Technical Requirements:** Pump identifiers (`pumpTag`, `description`, `pumpType`, `quantity`, `dutyStandby`), hydraulic parameters (flow rate, head, pressures), motor parameters (power, voltage, frequency, speed, phase), material specifications (casing, impeller, shaft, mechanical seal), operating conditions (fluid handled, temperature, viscosity, specific gravity, NPSHa, solids content, pH), and additional technical specifications, with explicit `missingCoreFields` and `CONFLICTING` / `AMBIGUOUS` flags.
- **Bidding Conditions:** Categorized conditions across `BID_SECURITY`, `FINANCIAL_ELIGIBILITY`, `EXPERIENCE_QUALIFICATION`, `TECHNICAL_STATUTORY_ELIGIBILITY`, `SUBMISSION_DEADLINE`, `COMMERCIAL_CONDITIONS`, `CONTRACTUAL_CONDITIONS`, and `OTHER_BIDDING_CONDITIONS`, preserving distinct lot/package scopes, missing core categories (`missingBiddingCategories`), conflicts, and unclassified obligations (`unresolvedItems`).

### Supported Formats & Boundaries
- **Supported Input Formats:** `.pdf` (digital PDFs and scanned PDFs when Tesseract OCR is available), `.xlsx` (OOXML Excel workbooks), and `.xls` (legacy OLE2 Excel workbooks).
- **Implementation Boundaries:**
  - Stateless in-JVM pipeline (no database, authentication, frontend UI, message broker, or LLM calls).
  - Temporary uploaded files are isolated in a configurable staging directory (`tis.parsing.temp-dir`) and deterministically deleted in `finally` blocks.
  - JSON contract is `provisional-1.0` until reconciled against the official Analyzer Technologies Challenge 2 specification (`TIS-002B`).

---

## B. Technology Stack

| Component / Library | Version | Role in System |
|---|---|---|
| Java | 21 (`--release 21`) | Target language & bytecode level (verified on Temurin JDK 25.0.4.1) |
| Spring Boot | `3.5.9` | Core application container & BOM |
| Spring Web | Managed (`3.5.9`) | Multipart REST controllers, `@RestControllerAdvice`, embedded Tomcat, Jackson |
| Spring Validation | Managed (`3.5.9`) | Jakarta Bean Validation (`@Validated` properties and DTO validation) |
| Spring Boot Actuator | Managed (`3.5.9`) | Health endpoint support (`/actuator/health`) |
| Apache PDFBox | `3.0.4` | PDF text extraction, encryption/corruption detection, page rendering for OCR |
| Apache POI (`poi`, `poi-ooxml`) | `5.4.0` | `.xls` and `.xlsx` workbook/formula parsing with cell provenance |
| Tesseract CLI (`OcrEngine` / `TesseractCliOcrService`) | External CLI | Optional external OCR invocation (`ProcessBuilder`) for low-text/scanned PDF pages |
| Maven | `3.9.9` | Build lifecycle, `-Xlint:all` compilation, packaging |
| Spring Boot Test (`JUnit 5`, `Mockito`, `MockMvc`, `AssertJ`) | Managed (`3.5.9`) | Unit, parser, controller, end-to-end integration, and concurrency tests |

---

## C. Architecture & Processing Pipeline

TIS is structured as a **layered modular monolith** under `com.tis.tenderintelligence` with an acyclic package dependency graph (`controller`/`health` → `service` → `parser`/`normalizer`/`extractor`/`validation` → `model`/`dto`/`config`/`exception`):

```text
Upload (MultipartFile)
  → Validation (FileValidationService + FileTypeDetector)
  → Document Parsing (DocumentParsingService → DocumentParserFactory → PdfDocumentParser / ExcelDocumentParser)
  → OCR Delegation (OcrEngine → OcrService → TesseractCliOcrService for low-text PDF pages)
  → Text Normalization (TextNormalizationService → WhitespaceNormalizer + UnitNormalizer)
  → Extraction (PumpRequirementExtractionService + BiddingConditionExtractionService)
  → JSON Assembly & Validation (StructuredJsonGenerationService + Jakarta Validator)
  → HTTP Response (TenderAnalysisController → TenderExtractionResponse / ErrorResponseDto)
```

For detailed diagrams, package contracts, and design rationale, see [ARCHITECTURE.md](docs/ARCHITECTURE.md).

---

## D. Project Structure

```text
Tender Intelligence System/
├── pom.xml
├── README.md
├── docs/
│   ├── API.md
│   ├── ARCHITECTURE.md
│   ├── CONFIGURATION.md
│   ├── PHASE_11_QA_REPORT.md
│   ├── PHASE_12_FINAL_REPORT.md
│   ├── RELEASE_CHECKLIST.md
│   ├── architecture/                  # Phase 02 design baselines
│   └── technical/                     # Technology stack & testing strategy
├── project-management/                # Charter, requirements, roadmap, tracker, criteria, logbook, ADRs
├── tests/                             # Phase test plans and verification notes
└── src/
    ├── main/
    │   ├── java/com/tis/tenderintelligence/
    │   │   ├── TenderIntelligenceApplication.java
    │   │   ├── config/                # AppProperties, OcrProperties, ParsingProperties, UploadProperties
    │   │   ├── controller/            # TenderAnalysisController, DocumentParsingController, DocumentUploadController
    │   │   ├── dto/                   # TenderExtractionResponse, DocumentMetadata, ExtractionSummary, ExtractionWarning, UnresolvedItem, DocumentParsingResponse, DocumentUploadResponse, ErrorResponseDto, HealthResponseDto
    │   │   ├── exception/             # GlobalExceptionHandler, ErrorCode, TisException hierarchy
    │   │   ├── extractor/             # PumpIdentifierExtractor, PumpParameterExtractor, BiddingConditionExtractor
    │   │   ├── health/                # HealthController
    │   │   ├── model/                 # Parsed*, Normalized*, Pump*, BiddingCondition*, SourceLocation, ExtractionStatus
    │   │   ├── normalizer/            # WhitespaceNormalizer, UnitNormalizer
    │   │   ├── parser/                # DocumentParser, DocumentParserFactory, PdfDocumentParser, ExcelDocumentParser, OcrEngine
    │   │   ├── service/               # TenderAnalysisService, DocumentParsingService, DocumentUploadService, HealthService, OcrService, TesseractCliOcrService, TextNormalizationService, PumpRequirementExtractionService, BiddingConditionExtractionService, StructuredJsonGenerationService
    │   │   └── validation/            # FileValidationService, FileTypeDetector
    │   └── resources/
    │       └── application.yml
    └── test/
        └── java/com/tis/tenderintelligence/
            ├── ArchitectureBoundariesTest.java
            ├── TenderIntelligenceApplicationTests.java
            ├── controller/            # DocumentParsingControllerTest, DocumentUploadControllerTest, TenderAnalysisControllerTest, TenderAnalysisIntegrationTest
            ├── dto/                   # TenderExtractionResponseValidationTest
            ├── exception/             # GlobalExceptionHandlerTest
            ├── extractor/             # BiddingConditionExtractorTest, PumpIdentifierExtractorTest, PumpParameterExtractorTest
            ├── health/                # HealthControllerTest
            ├── normalizer/            # UnitNormalizerTest, WhitespaceNormalizerTest
            ├── parser/                # DocumentParserFactoryTest, ExcelDocumentParserTest, PdfDocumentParserTest
            ├── qa/                    # PipelineEdgeCaseQaTest, EndToEndAndConcurrencyQaTest
            ├── service/               # BiddingConditionExtractionServiceTest, DocumentUploadServiceTest, PumpRequirementExtractionServiceTest, StructuredJsonGenerationServiceTest, TenderAnalysisServiceTest, TesseractCliOcrServiceTest, TextNormalizationServiceTest
            └── validation/            # FileTypeDetectorTest, FileValidationServiceTest
```

---

## E. Prerequisites

### Mandatory
- **Java 21+** JDK (compilation uses `--release 21`; verified on Temurin JDK `25.0.4.1`)
- **Apache Maven 3.9+** (verified with Maven `3.9.9`)

### Optional (Required Only for Live Scanned-PDF OCR)
- **Tesseract OCR** native CLI executable (`tesseract`) + language data (`eng` `tessdata` by default).
- Ensure `tesseract` is on the system `PATH`, or configure `TIS_OCR_EXECUTABLE` and `TIS_OCR_TESSDATA_PATH`.
- All unit, integration, and packaging checks run offline without Tesseract installed.

---

## F. Setup Instructions

```cmd
git clone https://github.com/mahesh-nibe-dev/tender-intelligence-system.git
cd "Tender Intelligence System"
mvn clean test
mvn clean package
```

> **Note:** Replace the directory name if you clone into `tender-intelligence-system`. Packaging produces `target/tender-intelligence-system-0.1.0-SNAPSHOT.jar`.

---

## G. Running the Application

Start locally with Maven:

```cmd
mvn spring-boot:run
```

Or run the packaged executable JAR:

```cmd
java -jar target/tender-intelligence-system-0.1.0-SNAPSHOT.jar
```

Default runtime configuration (`src/main/resources/application.yml`):
- **Server Port:** `8080` (`SERVER_PORT`)
- **Multipart Upload Limits:** max file size `10MB` (`TIS_UPLOAD_MAX_FILE_SIZE` / `TIS_UPLOAD_MAX_SIZE_BYTES=10485760`), max request size `12MB` (`TIS_UPLOAD_MAX_REQUEST_SIZE`)
- **Staging Temp Directory:** `${java.io.tmpdir}/tis-parsing` (`TIS_PARSING_TEMP_DIR`)
- **OCR Defaults:** `tis.ocr.enabled=true` (`TIS_OCR_ENABLED`), `executable-path=tesseract` (`TIS_OCR_EXECUTABLE`), `language=eng` (`TIS_OCR_LANGUAGE`), `dpi=200` (`TIS_OCR_DPI`), `timeout-seconds=30` (`TIS_OCR_TIMEOUT_SECONDS`)

See [CONFIGURATION.md](docs/CONFIGURATION.md) for the complete property reference.

---

## H. API Overview

### Primary Analysis Endpoint
- **Method & Path:** `POST /api/v1/tenders/analyze`
- **Content-Type:** `multipart/form-data`
- **Form Field:** `file` (`.pdf`, `.xlsx`, `.xls`, max `10MB` default)
- **Success:** `200 OK` returning `TenderExtractionResponse` (`schemaVersion: "provisional-1.0"`)

### Auxiliary Diagnostic Endpoints
- `GET /api/v1/health` — Returns service health JSON (`UP`, application name, UTC timestamp).
- `POST /api/v1/documents/upload` — Phase 4 validation-only check returning validated file metadata.
- `POST /api/v1/documents/parse` — Phase 5 validation + raw parsing output with provenance.

### Verified Error Responses (`ErrorResponseDto`)
All failures are handled centrally by `GlobalExceptionHandler` with zero stack-trace leakage:
- `400 Bad Request`: `MISSING_FILE`, `EMPTY_FILE`, `INVALID_FILENAME`, `INVALID_FILE_SIGNATURE`, `MIME_TYPE_MISMATCH`, `BAD_REQUEST`
- `405 Method Not Allowed`: `METHOD_NOT_ALLOWED`
- `413 Payload Too Large`: `FILE_TOO_LARGE`
- `415 Unsupported Media Type`: `UNSUPPORTED_FILE_TYPE`, `UNSUPPORTED_MEDIA_TYPE`
- `422 Unprocessable Entity`: `CORRUPTED_DOCUMENT`, `ENCRYPTED_DOCUMENT`, `DOCUMENT_PARSING_FAILED`
- `503 Service Unavailable`: `OCR_ENGINE_UNAVAILABLE` (e.g., scanned-only PDF when Tesseract is unavailable or disabled)
- `500 Internal Server Error`: `OCR_PROCESSING_FAILED`, `OUTPUT_VALIDATION_FAILED`, `JSON_SERIALIZATION_FAILED`, `INTERNAL_SERVER_ERROR`

For complete examples and cURL/CMD commands, see [API.md](docs/API.md).

---

## I. JSON Output (`provisional-1.0`)

`POST /api/v1/tenders/analyze` returns `TenderExtractionResponse`:
- `schemaVersion`: `"provisional-1.0"` (**not** the official Challenge 2 schema; pending `TIS-002B`)
- `document`: `{ fileName, format, parsingStatus, processedAt }`
- `extractionSummary`: `{ pumpCount, biddingConditionCount, unresolvedParameterCount, unresolvedConditionCount, totalUnresolvedCount, conflictCount, warningCount }`
- `pumpRequirements`: List of pump entries (`pumpTag`, `description`, `pumpType`, `quantity`, `dutyStandby`, categorized parameters, `missingCoreFields`, `sourceLocations`)
- `biddingConditions` & `biddingConditionsByCategory`: Categorized bidding conditions with `category`, `conditionType`, `conditionName`, `originalText`, `extractedValue`, `unit`, `status` (`EXTRACTED`, `MISSING`, `AMBIGUOUS`, `CONFLICTING`), `source`, `context`, `conflictingConditions`, `note`
- `missingBiddingCategories`: Expected core bidding categories absent from the document
- `unresolvedItems`: Unified unresolved/ambiguous pump parameters and unclassified bidding clauses with provenance
- `warnings`: Structured stage-tagged warnings (`{ sourceStage, message }`)

Representative `TenderExtractionResponse` excerpt:

```json
{
  "schemaVersion": "provisional-1.0",
  "document": {
    "fileName": "pump-tender-e2e.pdf",
    "format": "PDF",
    "parsingStatus": "SUCCESS",
    "processedAt": "2026-12-06T09:15:00Z"
  },
  "extractionSummary": {
    "pumpCount": 1,
    "biddingConditionCount": 3,
    "unresolvedParameterCount": 0,
    "unresolvedConditionCount": 0,
    "totalUnresolvedCount": 0,
    "conflictCount": 0,
    "warningCount": 0
  },
  "pumpRequirements": [
    {
      "pumpTag": "P-101",
      "description": "Centrifugal Pump",
      "pumpType": "Centrifugal",
      "hydraulicParameters": [
        {
          "parameterType": "FLOW_RATE",
          "parameterName": "Flow Rate",
          "rawValue": "150.00 m³/h",
          "numericValue": "150.00",
          "unit": "m³/h",
          "status": "EXTRACTED",
          "source": { "pageNumber": 1 },
          "conflictingValues": [],
          "note": null
        }
      ],
      "missingCoreFields": ["materialSpecifications"],
      "sourceLocations": [{ "pageNumber": 1 }]
    }
  ],
  "biddingConditions": [
    {
      "category": "BID_SECURITY",
      "conditionType": "EMD",
      "conditionName": "Earnest Money Deposit (EMD)",
      "originalText": "Bidder must submit an EMD of INR 5,00,000 valid for 180 days.",
      "extractedValue": "5,00,000",
      "unit": "INR",
      "status": "EXTRACTED",
      "source": { "pageNumber": 2 },
      "context": "Bid Security",
      "conflictingConditions": [],
      "note": null
    }
  ],
  "biddingConditionsByCategory": { "...": [] },
  "missingBiddingCategories": ["FINANCIAL_ELIGIBILITY", "EXPERIENCE_QUALIFICATION", "TECHNICAL_STATUTORY_ELIGIBILITY", "COMMERCIAL_CONDITIONS"],
  "unresolvedItems": [],
  "warnings": []
}
```

---

## J. Testing

- **Frameworks:** JUnit 5, Mockito, AssertJ, Spring Boot Test (`@SpringBootTest`, `@WebMvcTest`, `MockMvc`).
- **Categories Covered:**
  - Architecture boundary & acyclicity check (`ArchitectureBoundariesTest`)
  - Security & input validation (`FileTypeDetectorTest`, `FileValidationServiceTest`, `GlobalExceptionHandlerTest`)
  - Parsers & OCR guards (`PdfDocumentParserTest`, `ExcelDocumentParserTest`, `DocumentParserFactoryTest`, `TesseractCliOcrServiceTest`)
  - Text & unit normalizers (`WhitespaceNormalizerTest`, `UnitNormalizerTest`, `TextNormalizationServiceTest`)
  - Extractors (`PumpIdentifierExtractorTest`, `PumpParameterExtractorTest`, `PumpRequirementExtractionServiceTest`, `BiddingConditionExtractorTest`, `BiddingConditionExtractionServiceTest`)
  - JSON validation, HTTP integration & 8-thread concurrency (`TenderExtractionResponseValidationTest`, `StructuredJsonGenerationServiceTest`, `TenderAnalysisServiceTest`, `TenderAnalysisControllerTest`, `TenderAnalysisIntegrationTest`, `PipelineEdgeCaseQaTest`, `EndToEndAndConcurrencyQaTest`)
- **Execution Commands:**

```cmd
mvn clean test
mvn clean package
```

Latest verified suite: **117 tests across 28 test classes** (`0` failures, `0` errors, `0` skipped — see [PHASE_12_FINAL_REPORT.md](docs/PHASE_12_FINAL_REPORT.md) and [RELEASE_CHECKLIST.md](docs/RELEASE_CHECKLIST.md)).

---

## K. Known Limitations

1. **Live Tesseract OCR Unverified (`TIS-008` `IN_PROGRESS`):** Tesseract CLI is not installed on the development host. Mocked OCR recognition, timeout cleanup, and unavailable-OCR (`503 OCR_ENGINE_UNAVAILABLE`) paths pass; end-to-end live OCR recognition requires installing Tesseract on the target host.
2. **Official Challenge 2 Specification Pending (`TIS-002B` `BLOCKED`):** Official Analyzer Technologies Challenge 2 JSON schema, canonical taxonomy, and SLA contracts are not present in the workspace. The current `provisional-1.0` contract may require field-mapping reconciliation once confirmed.
3. **Rule-Based Extraction Boundaries:** Extraction relies on deterministic pattern/context rules rather than layout-coordinate table parsing or ML models; highly irregular scanned tables or multi-column PDF layouts without row cues may classify clauses into `unresolvedItems`.

---

## Documentation Index

- [Architecture Guide](docs/ARCHITECTURE.md)
- [API Reference](docs/API.md)
- [Configuration Guide](docs/CONFIGURATION.md)
- [Release Checklist](docs/RELEASE_CHECKLIST.md)
- [Phase 11 QA Report](docs/PHASE_11_QA_REPORT.md)
- [Phase 12 Final Report](docs/PHASE_12_FINAL_REPORT.md)
- [Task Tracker](project-management/TASK_TRACKER.md)
- [Acceptance Criteria](project-management/ACCEPTANCE_CRITERIA.md)
- [Development Logbook](project-management/DEVELOPMENT_LOGBOOK.md)
