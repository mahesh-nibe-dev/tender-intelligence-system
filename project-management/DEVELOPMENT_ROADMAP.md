# Development Roadmap: Tender Intelligence System (TIS)

**Last Updated:** 2026-12-06  
**Current Phase:** Phase 10 — System Integration (`VERIFIED` Provisional Contract — Ready for Phase 11 QA; Official Schema Reconciliation `TIS-002B` Pending)

---

## Phase Overview

| Phase | Name | Status | Gate / Exit Criteria |
|---|---|---|---|
| **01** | Requirement Analysis | `COMPLETE WITH DOCUMENTED ASSUMPTIONS` | Baseline FR/NFR, workflows, I/O, acceptance criteria complete (`TIS-002A`); official spec reconciliation (`TIS-002B`) pending review |
| **02** | System Architecture | `AWAITING_USER_REVIEW` | Modular monolith, component/data/error/testing/deployment designs complete; API/JSON contracts kept provisional until `TIS-002B` |
| **03** | Project Initialization | `VERIFIED` | `pom.xml` (`3.5.9`), Java 21 target, `application.yml`, `/api/v1/health`, `GlobalExceptionHandler`, and 7/7 tests verified |
| **04** | Document Upload and Validation | `VERIFIED` | `POST /api/v1/documents/upload`, extension + magic-byte + OOXML container + MIME + traversal + `10MB` provisional size checks, and 32/32 tests verified |
| **05** | Document Parsing | `IN_PROGRESS` | `PdfDocumentParser` (`TIS-006`) & `ExcelDocumentParser` (`TIS-007`) `VERIFIED`; `TesseractCliOcrService` (`TIS-008`) verified with mocked/unavailable OCR (live Tesseract host execution pending install) |
| **06** | Text Normalization | `VERIFIED` | `WhitespaceNormalizer` (NFC + safe whitespace), `UnitNormalizer` (non-converting unit standardization), `TextNormalizationService`, `NormalizedDocument`, and 65/65 tests verified |
| **07** | Pump Requirement Extraction | `VERIFIED` | `PumpIdentifierExtractor`, `PumpParameterExtractor`, `PumpRequirementExtractionService`, multi-pump association, conflict/ambiguity/missing handling, provenance, and 78/78 tests verified |
| **08** | Bidding Condition Extraction | `VERIFIED` | `BiddingConditionCategory` (A–H), `BiddingConditionType`, `BiddingConditionExtractor`, `BiddingConditionExtractionService`, missing/ambiguous/conflict/dedup handling, PDF/Excel provenance, and 88/88 tests verified |
| **09** | Structured JSON Generation | `VERIFIED` | Provisional unified `TenderExtractionResponse`, `DocumentMetadata`, `ExtractionSummary`, `UnresolvedItem`, `ExtractionWarning`, `StructuredJsonGenerationService`, Jackson serialization, Jakarta Validation, and 97/97 tests verified (Challenge 2 schema alignment deferred to `TIS-002B`) |
| **10** | System Integration | `VERIFIED` | `POST /api/v1/tenders/analyze`, `TenderAnalysisController`, `TenderAnalysisService`, global exception integration, and 106/106 tests verified (provisional contract pending `TIS-002B`) |
| **11** | Testing and Quality Assurance | `NOT_STARTED` | Full unit, integration, API, functional, negative, and regression suites passing |
| **12** | Documentation and Final Release | `NOT_STARTED` | Complete README/docs, release checklist passed, ready for GitHub submission |

---

## Detailed Phase Breakdown

### PHASE 01: Requirement Analysis
- Understand the official Analyzer Technologies Challenge 2 specification.
- Identify functional and non-functional requirements.
- Identify input formats and expected JSON outputs.
- Record assumptions and unresolved questions.
- **Test Plan (`tests/phase-01/`):** Requirements traceability and specification completeness review.

### PHASE 02: System Architecture
- Define modular monolithic architecture under `com.tis.tenderintelligence`.
- Define components, responsibilities, data flow, API contracts, and dependencies.
- **Test Plan (`tests/phase-02/`):** Architecture consistency and API contract review against requirements.

### PHASE 03: Project Initialization
- Configure Java 21 and Maven (`pom.xml`).
- Initialize Spring Boot 3 application and package structure (`src/main/java/com/tis/tenderintelligence/...`).
- Configure core dependencies and verify clean application startup and context load test.
- **Test Plan (`tests/phase-03/`):** Spring Boot context load and health/startup verification.

### PHASE 04: Document Upload and Validation
- Implement multipart file upload controller/service.
- Validate file formats, extensions/signatures, and upload size limits.
- Handle invalid/empty/oversized files and manage controlled temporary file storage.
- **Test Plan (`tests/phase-04/`):** Valid upload, oversized file, invalid format, empty file, path traversal prevention.

### PHASE 05: Document Parsing
- Implement PDF extraction (Apache PDFBox).
- Implement Excel extraction (Apache POI for `.xlsx`/`.xls`).
- Implement scanned PDF processing (Tesseract OCR).
- Preserve source references (page, sheet, row, cell).
- **Test Plan (`tests/phase-05/`):** Text PDF, multi-sheet Excel, scanned PDF, empty/corrupted document handling.

### PHASE 06: Text Normalization
- Normalize extracted text, encoding, and whitespace.
- Normalize units where appropriate while preserving numerical values and raw references.
- Organize extracted content into structured sections/blocks.
- **Test Plan (`tests/phase-06/`):** Whitespace cleanup, unit normalization accuracy, numeric preservation.

### PHASE 07: Pump Requirement Extraction
- Identify pump specifications and associate parameters with individual pumps.
- Extract parameter-value pairs (type, flow rate, head, pressure, motor power, materials, operating conditions, etc.).
- Handle missing values and preserve source references.
- **Test Plan (`tests/phase-07/`):** Single pump, multiple pumps, missing specs, unexpected formatting.

### PHASE 08: Bidding Condition Extraction
- Identify and categorize bidding conditions (eligibility, financial, experience, certifications, deadlines, qualifications, mandatory documents).
- Preserve source references.
- **Test Plan (`tests/phase-08/`):** Categorization accuracy, missing conditions, overlapping clauses.

### PHASE 09: Structured JSON Generation
- Define challenge-compliant output models/DTOs.
- Implement Jackson serialization and Jakarta Validation.
- Handle missing and ambiguous values cleanly.
- **Test Plan (`tests/phase-09/`):** Schema compliance, JSON validity, validation error handling.

### PHASE 10: System Integration
- Connect upload, validation, parsing, normalization, extraction, and JSON generation modules.
- Implement complete end-to-end processing workflow and global exception handling.
- **Test Plan (`tests/phase-10/`):** End-to-end integration tests across all supported document types.

### PHASE 11: Testing and Quality Assurance
- Execute comprehensive unit, integration, API, functional, negative, and regression tests.
- Validate extraction accuracy and JSON validity against approved test fixtures.
- **Test Plan (`tests/phase-11/`):** Full QA test report and regression suite verification.

### PHASE 12: Documentation and Final Release
- Complete `README.md`, architecture docs, API docs, and setup instructions.
- Execute `RELEASE_CHECKLIST.md` and prepare final GitHub submission.

---

## Phase 2 Readiness (Provisional Architecture Baseline)

Phase 2 (**System Architecture**) can begin upon user sign-off of Phase 1, keeping the **API endpoint contract** and **output JSON schema** strictly provisional until `OQ-01`, `OQ-02`, `OQ-04`, and `OQ-05` are confirmed:

1. **Proposed System Architecture:** Modular monolithic backend (`com.tis.tenderintelligence`) built with Java 21, Spring Boot 3, and Maven.
2. **Main Application Components:** `controller`, `service`, `parser`, `extractor`, `model`, `dto`, `validation`, `exception`, `config`, `util`.
3. **Component Responsibilities:** `controller` handles HTTP transport; `service` orchestrates workflow & temp-file lifecycle; `parser` isolates PDFBox/POI/Tesseract readers behind `DocumentParser`; `extractor` runs normalization, pump parameter extraction, and bid condition categorization; `validation` handles boundary and Jakarta DTO validation; `exception` provides centralized `@RestControllerAdvice` error mapping.
4. **Document-Processing Pipeline:** Upload → Boundary & Magic-Byte Validation → UUID Temp Storage → Format/Density Routing (PDFBox / POI / OCR) → Text & Unit Normalization → Deterministic Temp Cleanup.
5. **Extraction Pipeline:** Normalized Segmented Content (with Provenance) → Pump Boundary & Parameter Extraction + Bidding Condition Categorization → Conflict/Missing-Value Handling → DTO Assembly.
6. **Data Flow:** Multipart stream → Validated temp file → `ParsedDocument` (page/sheet/row segments) → `NormalizedDocument` → `TenderExtractionResult` → Validated Response DTO → JSON.
7. **Error-Handling Strategy:** Centralized `@RestControllerAdvice` returning consistent error JSON DTOs (`400`/`413`/`415`/`422`/`500`) with zero stack traces or tender text leaks.
8. **Testing Approach:** Offline JUnit 5 + Mockito unit tests (mocked OCR/parsers) + Spring Boot `MockMvc` integration tests under `src/test/java/`, with phase evidence under `tests/phase-XX/`.
9. **Decisions to Finalize Before Phase 3 Implementation:** Official output JSON schema (`OQ-02`), exact API endpoint & single/multi-file contract (`OQ-04`, `OQ-05`), mandatory input formats (`OQ-03`), configurable size/page/SLA bounds (`OQ-07`), unit conversion rule (`OQ-08`), and Tesseract environment verification (`ADR-006`, `OQ-09`).
