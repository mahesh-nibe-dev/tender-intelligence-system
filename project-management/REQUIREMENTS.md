# Requirements Specification: Tender Intelligence System (TIS)

**Document Status:** Draft — Awaiting Official Analyzer Technologies Challenge 2 Specification  
**Last Updated:** 2026-12-06  
**Source of Truth:** Official Analyzer Technologies Challenge 2 Specification *(Not yet present in repository)*

> [!IMPORTANT]
> Per project governance, no exact JSON schemas, output field names, extra file formats, or evaluation metrics are invented in this document. All specification-dependent details are marked **[AWAITING SPECIFICATION REVIEW]**.

---

## 1. Input Document Requirements

| ID | Requirement | Status | Notes |
|---|---|---|---|
| REQ-IN-01 | Accept text-based PDF documents (`.pdf`) | Baseline Scope | Extracted via Apache PDFBox |
| REQ-IN-02 | Accept Excel spreadsheets (`.xlsx`, `.xls`) | Baseline Scope | Extracted via Apache POI |
| REQ-IN-03 | Accept scanned PDF documents | Baseline Scope | Processed via Tesseract OCR |
| REQ-IN-04 | Accept additional formats required by official brief | **AWAITING SPECIFICATION REVIEW** | To be confirmed from Challenge 2 brief |
| REQ-IN-05 | Enforce file type, MIME/signature, and size limits | Baseline Scope | Limits to be finalized in Phase 01/04 |
| REQ-IN-06 | Handle empty, corrupted, or malformed uploads safely | Baseline Scope | Must return structured validation errors |

---

## 2. Functional Requirements

### 2.1 Document Ingestion & Processing
- **FR-01:** Provide REST API endpoint(s) to upload and process tender documents. *(Exact URI, parameters, and synchronous/asynchronous behavior: **AWAITING SPECIFICATION REVIEW**).*
- **FR-02:** Store uploaded files only in controlled temporary storage and clean them up deterministically after processing.
- **FR-03:** Route documents to the appropriate parser (text PDF, Excel, scanned PDF/OCR, or hybrid fallback) based on validated format and content characteristics.
- **FR-04:** Preserve source references (e.g., document name, page number, sheet/row/cell reference) throughout parsing, normalization, and extraction.

### 2.2 Text Normalization
- **FR-05:** Normalize extracted text (whitespace, line breaks, encoding artifacts) without altering or corrupting numerical values.
- **FR-06:** Normalize engineering units where appropriate while preserving raw/original values or provenance as required. *(Exact unit conversion rules: **AWAITING SPECIFICATION REVIEW**).*

### 2.3 Pump-Specific Technical Requirement Extraction
- **FR-07:** Identify individual pumps or pump line items within a tender document and associate extracted parameters with each respective pump.
- **FR-08:** Extract pump technical parameters, including:
  - Pump type
  - Flow rate
  - Head
  - Pressure
  - Motor power
  - Material specifications
  - Operating conditions
  - Other technical parameters present in the tender *(Exact canonical field list: **AWAITING SPECIFICATION REVIEW**)*
- **FR-09:** Handle missing, partial, or ambiguous parameter values explicitly without fabricating defaults.

### 2.4 Bidding Condition Extraction
- **FR-10:** Identify and categorize bidding conditions present in the tender, including:
  - Eligibility requirements
  - Financial criteria
  - Previous experience
  - Certifications
  - Submission deadlines
  - Technical qualifications
  - Mandatory documentation
  - Other bidding conditions *(Exact categories and structure: **AWAITING SPECIFICATION REVIEW**)*
- **FR-11:** Preserve source references for every extracted bidding condition.

### 2.5 Structured JSON Output
- **FR-12:** Serialize extracted pump requirements and bidding conditions into structured JSON using Jackson. *(Exact JSON schema, field naming, nesting, and null-handling rules: **AWAITING SPECIFICATION REVIEW**).*
- **FR-13:** Validate generated output models using Jakarta Validation prior to returning API responses.

---

## 3. Non-Functional Requirements

| ID | Category | Requirement | Status |
|---|---|---|---|
| NFR-01 | Architecture | Modular monolithic backend in Java 21 & Spring Boot 3 | Approved Baseline |
| NFR-02 | Security | Prevent path traversal, restrict upload size, never execute uploaded content | Mandatory |
| NFR-03 | Privacy/Logging | Do not log sensitive tender document contents unnecessarily | Mandatory |
| NFR-04 | Configuration | Externalize environment-specific paths and limits via configuration properties | Mandatory |
| NFR-05 | Reliability | Consistent exception handling with meaningful HTTP status codes and error DTOs | Mandatory |
| NFR-06 | Performance | Processing latency, max file size, and memory limits | **AWAITING SPECIFICATION REVIEW** |
| NFR-07 | Accuracy | Extraction precision/recall benchmarks and evaluation criteria | **AWAITING SPECIFICATION REVIEW** |

---

## 4. Expected Outputs

- Structured JSON payload representing extracted pump technical requirements, bidding conditions, and any required metadata/source references.
- **Exact JSON Schema:** **AWAITING SPECIFICATION REVIEW** (Official Analyzer Technologies Challenge 2 document).

---

## 5. Assumptions and Unresolved Questions

### 5.1 Initial Assumptions
1. The system will operate as a single-process RESTful backend service without external message brokers or distributed caches unless Challenge 2 requires otherwise.
2. Tesseract OCR native binaries/language data will be available in the execution environment (local or containerized) when Phase 05 OCR integration is implemented.
3. Sample tender documents and the official Challenge 2 brief will be supplied before finalizing extraction rules and JSON schemas.

### 5.2 Unresolved Questions (Blockers for Phase 01 Completion)
1. **Official Specification:** Where is the official Analyzer Technologies Challenge 2 brief and schema definition?
2. **API Contract:** Does the challenge mandate specific REST endpoint paths, multipart field names, batch uploads, or CLI vs. HTTP execution?
3. **JSON Schema:** What is the exact required JSON output structure, data types, unit representation, and missing-value convention (`null`, omitted, `"N/A"`, confidence score)?
4. **Additional Formats:** Are `.docx`, `.csv`, `.txt`, or image files (`.png`, `.jpg`) required in addition to PDF and Excel?
5. **Evaluation Criteria:** How will extraction accuracy and system performance be evaluated?
6. **Language Support:** Are tender documents strictly in English, or are multilingual tenders (requiring additional Tesseract traineddata) in scope?
