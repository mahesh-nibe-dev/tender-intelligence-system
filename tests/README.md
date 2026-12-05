# Test Evidence & Phase Documentation (`tests/`)

This directory holds **phase-level test plans, scenario checklists, and verification evidence summaries** for the Tender Intelligence System (TIS).

> [!IMPORTANT]
> All executable Java tests (JUnit 5, Mockito, Spring Boot Test) MUST reside in Maven's standard `src/test/java/` directory once Phase 03 is initialized. Do NOT place duplicate or non-executable Java test classes inside `tests/`.

---

## Phase Directory Index

| Directory | Phase | Focus |
|---|---|---|
| `phase-01/` | Requirement Analysis | Specification traceability & requirements review checklist |
| `phase-02/` | System Architecture | Component, data flow, and API contract review |
| `phase-03/` | Project Initialization | Maven build & Spring Boot startup verification |
| `phase-04/` | Document Upload and Validation | Multipart upload, size/format validation, security/path traversal tests |
| `phase-05/` | Document Parsing | PDFBox, Apache POI, and Tesseract OCR parsing & error handling |
| `phase-06/` | Text Normalization | Whitespace, encoding, unit normalization, numeric integrity |
| `phase-07/` | Pump Requirement Extraction | Single/multi-pump parameter extraction, missing values, source refs |
| `phase-08/` | Bidding Condition Extraction | Condition categorization, eligibility, mandatory docs, source refs |
| `phase-09/` | Structured JSON Generation | Schema compliance, Jackson serialization, Jakarta Validation |
| `phase-10/` | System Integration | End-to-end pipeline & global exception handling |
| `phase-11/` | Testing and Quality Assurance | Full unit, integration, API, functional, negative, and regression QA |
