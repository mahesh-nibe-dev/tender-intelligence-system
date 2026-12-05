# Component Design: Tender Intelligence System (TIS)

**Status:** Baseline Design (Pending Phase 02 Detailed Design & Challenge 2 Specification)  
**Last Updated:** 2026-12-06

---

## 1. Core Components

### 1.1 API Layer (`controller`, `dto`, `exception`)
- **TenderController** *(planned)*: Exposes document processing REST endpoint(s), delegates to `service`, returns structured DTOs.
- **GlobalExceptionHandler** *(planned)*: Maps validation errors, unsupported media types, parsing failures, and unexpected errors into consistent error DTOs without leaking stack traces.

### 1.2 Workflow Orchestration (`service`)
- **TenderProcessingService** *(planned)*: Coordinates:
  1. File validation and controlled temporary storage creation.
  2. Parser selection and execution.
  3. Text and unit normalization.
  4. Pump requirement extraction.
  5. Bidding condition extraction.
  6. Output DTO mapping and validation.
  7. Guaranteed temporary file cleanup.

### 1.3 Document Parsing (`parser`)
- **DocumentParser** *(planned interface)*: Common abstraction for format-specific parsers returning structured parsed document segments with provenance.
- **PdfTextParser** *(planned)*: Uses Apache PDFBox to extract text per page; detects whether a PDF lacks extractable text (scanned PDF candidate).
- **ExcelDocumentParser** *(planned)*: Uses Apache POI to iterate sheets, rows, and cells for `.xlsx` and `.xls`, preserving sheet/row/cell coordinates.
- **ScannedPdfOcrParser** *(planned)*: Renders PDF pages (PDFBox) and invokes Tesseract OCR to extract text with page references.

### 1.4 Normalization & Extraction (`extractor`, `util`)
- **TextNormalizer** *(planned)*: Cleans whitespace, line breaks, and encoding anomalies while preserving numerical precision and source references.
- **PumpRequirementExtractor** *(planned)*: Identifies pump instances/sections and extracts technical parameters (pump type, flow rate, head, pressure, motor power, material specifications, operating conditions, etc.).
- **BiddingConditionExtractor** *(planned)*: Identifies and categorizes bidding conditions (eligibility, financial criteria, experience, certifications, deadlines, technical qualifications, mandatory documentation).

### 1.5 Validation & Configuration (`validation`, `config`)
- **FileValidator** *(planned)*: Validates file presence, non-zero size, max size, filename safety, and supported format.
- **OutputValidator** *(planned)*: Applies Jakarta Validation rules against the generated response model before serialization.
- **StorageProperties / OcrProperties** *(planned)*: `@ConfigurationProperties` classes binding external configuration cleanly.

---

## 2. Design Principles

- **Single Responsibility:** Parsers only read documents; normalizers only clean/standardize text; extractors only identify domain data.
- **Meaningful Interfaces:** Introduce interfaces only where multiple implementations or clean test mocking exist (e.g., `DocumentParser`, extractors).
- **No Premature Detail:** Exact extractor heuristics and DTO field mappings will be finalized after Phase 01 reviews the official Challenge 2 specification.
