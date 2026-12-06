# Requirements Specification: Tender Intelligence System (TIS)

**Document Status:** Complete with Documented Assumptions (Official Challenge 2 Reconciliation Pending)  
**Last Updated:** 2026-12-06  
**Phase:** Phase 01 — Requirement Analysis  
**Source of Truth:** Official Analyzer Technologies Challenge 2 Specification *(Not present in repository)*

> [!IMPORTANT]
> **Strict Non-Invention Rule:** Confirmed baseline requirements, proposed enhancements, assumptions, and open questions are strictly separated. No official output JSON schema, API endpoint contract, supported extra formats, or numerical performance SLAs have been invented.

---

## 1. Project Overview

The **Tender Intelligence System (TIS)** is a modular monolithic backend document intelligence application built with **Java 21** and **Spring Boot 3**. It is designed to help a pump manufacturer's **Sales Engineers** ingest industrial tender documents (text-based PDFs, Excel spreadsheets, and scanned/image-based PDFs), extract **pump-specific technical requirements** and **bidding conditions**, validate the extracted information, and generate **structured JSON** output with source provenance.

---

## 2. Business Problem

Industrial pump manufacturers regularly receive Request for Quotation (RFQ) and tender packages spanning tens to hundreds of pages across mixed file formats—native text PDFs, multi-sheet Excel workbooks, and scanned or image-based PDFs. Sales Engineers must manually read these files to determine both the engineering parameters needed to size/select pumps and the commercial/legal conditions required to qualify and submit a compliant bid.

---

## 3. Problem Statement

Sales Engineers currently spend excessive manual effort reading heterogeneous tender documents, copying pump parameters and bidding rules into notes or spreadsheets, and cross-checking scattered tables. This manual workflow is slow, error-prone, inconsistent across engineers, and lacks reliable source traceability—increasing the risk of missed specifications, overlooked bid deadlines, or disqualified proposals.

---

## 4. Target Users

| User Role | Primary Responsibility | How They Use TIS |
|---|---|---|
| **Sales Engineer (Primary)** | Evaluate tender feasibility, gather pump duty parameters, and verify bid eligibility | Submits tender files to TIS and reviews structured JSON output and source references |
| **Bid / Proposal Coordinator (Secondary)** | Compile mandatory compliance forms, certifications, and commercial submissions | Uses extracted bidding conditions, deadlines, and mandatory document lists |
| **Application / Engineering Lead (Secondary)** | Validate hydraulic duty points, materials, and operating conditions | Reviews per-pump technical extractions and source page/sheet references |

### Existing Manual Workflow vs. Expected Benefits
- **Existing Manual Workflow:** Download tender files → open PDFs/Excel manually → visually scan tables/clauses and retype values → search commercial sections for deadlines and eligibility → compile manual summary notes.
- **Manual Workflow Problems:** High review time, human transcription errors, missed parameters across multi-page/multi-sheet documents, inconsistent formatting, and lack of page/row traceability.
- **Expected Benefits:** Faster tender triage, consistent machine-readable JSON output, preserved source provenance, explicit surfacing of missing/ambiguous values, and early visibility into bid disqualifiers.

---

## 5. Business Objectives

1. Reduce the manual effort required for Sales Engineers to extract pump technical requirements and bidding conditions from tender documents.
2. Support heterogeneous tender inputs (text PDFs, `.xlsx`/`.xls` workbooks, and scanned/image-based PDFs) through a unified processing workflow.
3. Produce validated, schema-compliant structured JSON output with traceable source references.
4. Prevent silent fabrication of missing or ambiguous engineering/commercial data.

---

## 6. Project Scope

### 6.1 MVP Scope (`P0` Target)
Achievable within the challenge timeline as a stateless Java 21 / Spring Boot 3 modular monolith (`com.tis.tenderintelligence`):
- Document upload via proposed REST API (`FR-01` — contract pending official confirmation) and controlled temporary storage (`FR-02`).
- Format detection via extension and magic bytes (`FR-03`), plus text-PDF vs. scanned-PDF detection (`FR-04`).
- Boundary validation rejecting missing, empty, oversized, unsupported, path-traversal, or corrupted files (`FR-05`, `FR-06`).
- Text extraction from multi-page text PDFs via Apache PDFBox (`FR-07`).
- Multi-sheet `.xlsx`/`.xls` extraction via Apache POI (`FR-09`).
- Scanned PDF OCR extraction via PDFBox rendering + Tesseract OCR (`FR-11`).
- Whitespace/encoding normalization (`FR-14`) and numeric/unit integrity preservation (`FR-15`).
- Pump-specific technical requirement extraction (`FR-17`), multi-pump association (`FR-18`), and explicit missing-value handling (`FR-19`).
- Bidding condition extraction (`FR-20`) with source provenance (`FR-21`).
- Output validation via Jakarta Validation (`FR-23`), Jackson JSON generation (`FR-25`, `FR-26`), and standardized error handling (`FR-27`).

### 6.2 Deferred Features (Post-MVP — `P1`/`P2` or Future Releases)
- Asynchronous job submission and status polling for very large batch tenders.
- Persistent database storage (PostgreSQL/H2) for tender history and audit trails.
- Interactive web frontend / Sales Engineer review UI.
- ML/LLM semantic extraction or human-in-the-loop annotation workflows.
- Multilingual OCR packs beyond English (`eng`).
- Direct ERP, CRM, or CPQ connectors.

### 6.3 Out-of-Scope Features
- Microservices, Apache Kafka, Redis, or Kubernetes infrastructure.
- Automated hydraulic pump selection, curve calculation, or commercial pricing/quoting.
- Execution of uploaded document macros, scripts, or external links.
- Unrequested cloud infrastructure provisioning.

---

## 7. Functional Requirements

### Priority & Status Definitions
- **Priorities:** `P0` = Essential for minimum viable submission | `P1` = Important | `P2` = Optional enhancement
- **Statuses:**
  - `CONFIRMED_BASELINE` — Established from project brief & Phase 1 context
  - `CONFIRMED_PENDING_SPEC` — Capability confirmed, exact schema/contract/format details await official Challenge 2 specification
  - `PROPOSED` — Architect/BA-recommended enhancement; not assumed mandatory unless confirmed

| ID | Category | Description | Priority | Status | Expected Behavior & Verification Method |
|---|---|---|---|---|---|
| **FR-01** | Document Upload | Accept tender document uploads through the application interface (proposed REST multipart endpoint). | `P0` | `CONFIRMED_PENDING_SPEC` | Accept supported tender files and return structured JSON; reject missing file parts with `400`. Exact URI, single vs. multi-file payload, and field names pending `OQ-04`/`OQ-05`. **Verify:** MockMvc API integration test. |
| **FR-02** | Document Upload | Persist uploaded files strictly in an isolated temporary directory with generated UUID names and delete them deterministically after processing. | `P0` | `CONFIRMED_BASELINE` | Never use client filenames on disk; clean up temp files in `finally` on both success and failure. **Verify:** Integration test asserting temp dir is empty post-request. |
| **FR-03** | File Type Detection | Detect true document format using both extension and magic-byte/container signature inspection. | `P0` | `CONFIRMED_BASELINE` | Verify `%PDF-` for PDF, OOXML `PK` for `.xlsx`, OLE2 header for `.xls`; reject spoofed extensions. **Verify:** Unit test with spoofed file headers. |
| **FR-04** | File Type Detection | Distinguish native text PDFs from scanned/image-based PDFs per page. | `P0` | `CONFIRMED_BASELINE` | Inspect extractable character density per PDF page; route pages lacking text to OCR (supporting mixed text+scan PDFs). **Verify:** Unit test with text PDF, scan PDF, and mixed PDF fixtures. |
| **FR-05** | File Validation | Reject missing, zero-byte, unsupported, or oversized file uploads prior to parsing. | `P0` | `CONFIRMED_BASELINE` | Return `400` for missing/empty, `415` (or `400`) for unsupported format, and `413` when exceeding configurable max size (`OQ-07`). **Verify:** Negative API tests. |
| **FR-06** | File Validation | Sanitize reported filename metadata against path traversal and reject corrupted/unreadable file containers cleanly. | `P0` | `CONFIRMED_BASELINE` | Strip `../` and path prefixes in metadata/logs; catch corrupt PDF/Excel errors and return `422`/`400` error JSON. **Verify:** Security & negative unit/API tests. |
| **FR-07** | PDF Processing | Extract text sequentially from multi-page text-based PDFs using Apache PDFBox while retaining page provenance. | `P0` | `CONFIRMED_BASELINE` | Produce page-indexed text segments (`1..N`) in document order. **Verify:** PDFBox unit test with multi-page PDF fixture. |
| **FR-08** | PDF Processing | Preserve layout/tabular alignment during PDF text extraction where feasible. | `P1` | `PROPOSED` | Keep table row/column labels aligned for downstream extractors instead of interleaving columns. **Verify:** Unit test on tabular PDF fixture. |
| **FR-09** | Excel Processing | Extract content from multi-sheet `.xlsx` and `.xls` workbooks using Apache POI with sheet/row/cell provenance. | `P0` | `CONFIRMED_BASELINE` | Iterate visible sheets, rows, and cells; evaluate cached/formula values safely; handle empty sheets gracefully. **Verify:** POI unit tests for `.xlsx` and `.xls` fixtures. |
| **FR-10** | Excel Processing | Propagate merged-cell and multi-row header context in Excel pump schedules. | `P1` | `PROPOSED` | Resolve spanned cell regions so dependent rows retain category/header context. **Verify:** Unit test with merged-cell Excel fixture. |
| **FR-11** | Scanned & OCR | Extract text from scanned/image-based PDFs via PDFBox page rendering and Tesseract OCR with page provenance. | `P0` | `CONFIRMED_BASELINE` | Render scanned pages at configurable DPI, invoke Tesseract OCR, preserve page numbers, and surface clear error if OCR binary/`tessdata` is missing. **Verify:** OCR unit/integration tests (mocked & local fixture). |
| **FR-12** | Scanned & OCR | Support standalone image uploads (`.png`, `.jpg`, `.tiff`) if required by the official specification. | `P1` | `CONFIRMED_PENDING_SPEC` | Route approved standalone image formats directly to Tesseract OCR (`OQ-03`). **Verify:** Parser unit test if confirmed in scope. |
| **FR-13** | Scanned & OCR | Apply lightweight image preprocessing (grayscale/contrast/DPI scaling) prior to OCR. | `P2` | `PROPOSED` | Improve OCR legibility on low-contrast scans without distorting numeric digits. **Verify:** Comparative fixture test. |
| **FR-14** | Text Normalization | Normalize whitespace, line breaks, and encoding artifacts across all parser outputs. | `P0` | `CONFIRMED_BASELINE` | Collapse redundant spaces, repair broken line hyphens, and normalize symbols (`m³`, `°C`) while keeping logical breaks and provenance. **Verify:** Normalizer unit tests. |
| **FR-15** | Text Normalization | Preserve numerical values exactly and standardize unit labels safely. | `P0` | `CONFIRMED_BASELINE` | Retain original value and unit strings alongside standardized unit labels (`OQ-08`); never round or alter numbers. **Verify:** Unit tests on decimals, ranges, and mixed units. |
| **FR-16** | Text Normalization | Segment normalized content into candidate technical vs. commercial/bidding sections. | `P1` | `PROPOSED` | Tag document sections to guide extractors without discarding unclassified content. **Verify:** Unit test on mixed tender text. |
| **FR-17** | Pump Extraction | Extract core pump technical parameters: pump type, flow rate, head, pressure, motor power, material specifications, operating conditions, and other tender technical parameters. | `P0` | `CONFIRMED_PENDING_SPEC` | Extract parameter-value pairs with units and provenance; exact canonical field names pending Challenge 2 spec (`OQ-02`). **Verify:** Extractor unit tests against annotated fixtures. |
| **FR-18** | Pump Extraction | Associate extracted technical parameters with individual pumps when a tender specifies multiple pumps. | `P0` | `CONFIRMED_BASELINE` | Detect pump tags/item boundaries and group parameters under distinct pump entries without cross-contamination. **Verify:** Multi-pump tender unit test. |
| **FR-19** | Pump Extraction | Handle missing, partial, or ambiguous pump specifications explicitly without fabricating values. | `P0` | `CONFIRMED_BASELINE` | Leave absent fields unset/`null` (or spec marker) and retain raw/ambiguous indicators when uncertain. **Verify:** Sparse-tender negative/unit test. |
| **FR-20** | Bid Extraction | Extract and categorize bidding conditions: eligibility requirements, financial criteria, previous experience, certifications, submission deadlines, technical qualifications, mandatory documentation, and other conditions. | `P0` | `CONFIRMED_PENDING_SPEC` | Capture bidding clauses under structured categories; exact taxonomy pending Challenge 2 spec (`OQ-02`). **Verify:** Extractor unit tests on commercial tender clauses. |
| **FR-21** | Bid Extraction | Preserve source references (document, page, or sheet/row/cell) for every extracted bidding condition. | `P0` | `CONFIRMED_BASELINE` | Attach verifiable provenance metadata to every extracted condition item. **Verify:** Extractor unit test asserting non-empty provenance. |
| **FR-22** | Bid Extraction | Flag time-sensitive bid deadlines and mandatory compliance blockers in summary metadata. | `P2` | `PROPOSED` | Surface critical deadlines/mandatory attachments if permitted by final schema. **Verify:** Unit test on deadline/certification clauses. |
| **FR-23** | Output Validation | Validate extracted output DTOs using Jakarta Validation and domain integrity checks before serialization. | `P0` | `CONFIRMED_BASELINE` | Enforce structural constraints and detect invalid internal states before returning JSON. **Verify:** Validator unit tests. |
| **FR-24** | Output Validation | Record non-fatal extraction warnings for partial OCR failures, low-confidence spans, or conflicting values. | `P1` | `PROPOSED` | Surface warnings without discarding valid extracted fields when schema permits metadata. **Verify:** Partial/conflicting fixture test. |
| **FR-25** | JSON Generation | Serialize validated domain DTOs into well-formed UTF-8 JSON using Jackson matching the official Challenge 2 schema. | `P0` | `CONFIRMED_PENDING_SPEC` | Emit valid JSON conforming to official Challenge 2 field names, types, and null rules (`OQ-02`). **Verify:** Jackson serialization & schema tests. |
| **FR-26** | JSON Generation | Emit valid structured JSON when a readable tender contains zero matching pump specs or bidding conditions. | `P0` | `CONFIRMED_BASELINE` | Return `200 OK` with empty collections/`null` fields per schema rather than throwing errors. **Verify:** Irrelevant-document integration test. |
| **FR-27** | Error & Status | Return consistent, standardized error JSON payloads via centralized `@RestControllerAdvice`. | `P0` | `CONFIRMED_BASELINE` | Map all `4xx`/`5xx` failures to structured error DTOs containing status, error code, safe message, and timestamp without stack traces or file text leaks. **Verify:** MockMvc negative & exception tests. |
| **FR-28** | Error & Status | Report processing status (`SUCCESS`, `PARTIAL_SUCCESS`, `FAILED`) and expose a service health endpoint. | `P1` | `PROPOSED` | Provide operational health check (`200 OK`) and explicit processing outcome status if schema permits. **Verify:** Health endpoint & status integration tests. |

---

## 8. Non-Functional Requirements

> [!NOTE]
> Unspecified numerical SLA targets are marked **OPEN QUESTION** (`OQ-07`) rather than invented.

| ID | Category | Priority | Requirement Description | Status | Verification Method |
|---|---|---|---|---|---|
| **NFR-01** | **Performance** | `P0` | Process typical tender documents with bounded memory (page-by-page PDF rendering, streaming/iterative workbook reading). Numerical latency/size/page limits: **OPEN QUESTION (`OQ-07`)**. | `CONFIRMED_PENDING_SPEC` | Profiling / bounded-memory integration test in Phase 10–11 |
| **NFR-02** | **Reliability** | `P0` | Handle empty, corrupted, password-protected, or partially unreadable documents without JVM crash or leaked file handles/temp files. | `CONFIRMED_BASELINE` | Negative test suite & temp-dir cleanup assertions |
| **NFR-03** | **Maintainability** | `P0` | Follow modular monolithic package separation (`com.tis.tenderintelligence.*`), single-responsibility components, and externalized Spring configuration properties. | `CONFIRMED_BASELINE` | Architecture/code inspection & package structure review |
| **NFR-04** | **Scalability** | `P1` | Maintain stateless request execution with isolated per-request UUID temp storage so concurrent requests do not collide. Concurrency target: **OPEN QUESTION (`OQ-07`)**. | `CONFIRMED_PENDING_SPEC` | Concurrent request integration test in Phase 11 |
| **NFR-05** | **Security** | `P0` | Prevent path traversal, validate magic bytes, enforce configurable upload limits, never execute macros/scripts, keep secrets out of Git, and avoid logging sensitive tender contents. Auth requirement: **OPEN QUESTION (`OQ-05`)**. | `CONFIRMED_BASELINE` | Security negative tests & log inspection |
| **NFR-06** | **Input Validation** | `P0` | Validate multipart presence, headers, file size bounds, and file signatures at the API boundary before invoking parsers. | `CONFIRMED_BASELINE` | Boundary API tests via MockMvc |
| **NFR-07** | **Error Handling** | `P0` | Map all handled and unexpected exceptions centrally to deterministic HTTP status codes and safe JSON error DTOs. | `CONFIRMED_BASELINE` | `@RestControllerAdvice` unit & MockMvc tests |
| **NFR-08** | **Data Integrity** | `P0` | Preserve raw numerical precision, units, ranges, and source provenance throughout the pipeline; never fabricate missing data. | `CONFIRMED_BASELINE` | Normalizer & extractor unit tests with exact assertions |
| **NFR-09** | **Testability** | `P0` | Decouple parsing, normalization, extraction, and validation behind clean units testable offline with JUnit 5, Mockito, and Spring Boot Test. Official fixtures: **OPEN QUESTION (`OQ-06`)**. | `CONFIRMED_BASELINE` | Automated `mvn test` / `mvn verify` execution (Phase 03+) |

---

## 9. Constraints

1. **Source of Truth:** The official **Analyzer Technologies Challenge 2** specification governs final JSON schemas, supported formats, API contracts, and evaluation criteria.
2. **Technology Baseline:** Java 21, Spring Boot 3, Maven, Apache PDFBox, Apache POI, Tesseract OCR, Jackson, Jakarta Validation, JUnit 5, Mockito, Spring Boot Test.
3. **Architectural Constraint:** Modular monolithic architecture only; avoid microservices, Kafka, Redis, Kubernetes, or unnecessary frontend/LLM complexity unless officially required.
4. **Phased Delivery:** Business implementation (Phase 03+) must not start before Phase 01 review and Phase 02 architecture design.
5. **Security Constraint:** Uploaded files must never be executed or stored using untrusted client paths.

---

## 10. Assumptions *(Not Official Requirements)*

- **ASM-01:** Tender documents are predominantly in **English** (`eng` Tesseract language pack baseline).
- **ASM-02:** MVP request processing is synchronous per single tender file within standard HTTP request lifecycles.
- **ASM-03:** Tesseract OCR native binaries and `tessdata` will be available on the host (or configured path) when Phase 05 OCR runs.
- **ASM-04:** Tender documents are unencrypted; password-protected files will be rejected with a structured error.
- **ASM-05:** Extraction relies on deterministic parsing, rule/pattern matching, and structural table analysis rather than paid external LLM APIs.
- **ASM-06:** Configurable upload size and page-count safety bounds can be externalized in `application.yml` until official limits are provided.

---

## 11. Dependencies

| Dependency | Type | Purpose / Impact |
|---|---|---|
| Official Analyzer Technologies Challenge 2 Brief | External Specification | Required to unblock `OQ-01`–`OQ-09` and lock exact JSON schema & API contract |
| Java 21 JDK & Apache Maven | Build / Runtime | Required in Phase 03+ to compile, package, and run tests |
| Spring Boot 3 (Web, Validation, Test) | Framework | REST endpoints, DI, configuration properties, Jackson, Jakarta Validation |
| Apache PDFBox | Library | PDF text extraction and PDF-to-image rendering |
| Apache POI | Library | `.xlsx` and `.xls` spreadsheet parsing |
| Tesseract OCR (native + Java wrapper) | External Native / Library | OCR text extraction from scanned PDF pages |
| Sample Tender Documents | Test Data | Required to benchmark extraction rules against realistic pump tenders |

---

## 12. Open Questions (`OQ-01` through `OQ-09`)

**Allowed Statuses:** `RESOLVED` | `PROPOSED` | `NEEDS USER CONFIRMATION` | `BLOCKING` | `NON-BLOCKING`

| ID | Question | Current Status | Proposed Default | Evidence | Impact | Required Action |
|---|---|---|---|---|---|---|
| **OQ-01** | Where is the official **Analyzer Technologies Challenge 2** specification document? | `BLOCKING` | None — official brief cannot be assumed | Inspected entire workspace; only governance/architecture docs exist (`git log` shows `4d16b9a`, `9b72675`) | Blocks `TIS-002B` reconciliation, final `API_DESIGN.md`, and freezing exact schemas (`FR-01`, `FR-17`, `FR-20`, `FR-25`) | User must provide or confirm the official Challenge 2 specification |
| **OQ-02** | What is the exact **output JSON schema** (field names, nesting, arrays vs. objects, missing-value representation, source provenance fields)? | `BLOCKING` | Provisional conceptual model documented in `INPUT_OUTPUT_SPECIFICATION.md` (not frozen) | `REQUIREMENTS.md`, `API_DESIGN.md`, and `INPUT_OUTPUT_SPECIFICATION.md` all mark schema pending | Blocks Phase 03/09 DTO classes (`dto`), Jackson annotations, and JSON schema tests (`FR-25`) | User must confirm official output JSON schema from Challenge 2 brief |
| **OQ-03** | What exact **input formats** are mandatory beyond `.pdf`, `.xlsx`, `.xls`, and scanned PDFs (e.g., `.docx`, `.csv`, `.png`, `.jpg`, `.tiff`, `.zip`)? | `NEEDS USER CONFIRMATION` | Baseline `.pdf`, `.xlsx`, `.xls`, and scanned PDFs; keep `DocumentParser` extensible (`NON-BLOCKING` for Phase 2) | Confirmed formats appear in Charter and Phase 1 context; extra formats not confirmed | Affects parser components (`FR-12`) and boundary `FileValidator` allow-list (`FR-05`) | User confirms whether `.docx`, `.csv`, standalone images, or archives are required |
| **OQ-04** | Does the API accept **one file per request** or **multiple files (a complete tender bundle)** per request? | `NEEDS USER CONFIRMATION` | Single-file multipart upload in MVP, designed cleanly in `service` to allow bundle extension (`NON-BLOCKING` for Phase 2) | Phase 1 context describes tender document upload without specifying batch API | Affects `TenderController` signature, cross-document aggregation, and provenance (`FR-01`) | User confirms single-file vs. multi-file tender bundle requirement |
| **OQ-05** | What are the expected **endpoint paths**, HTTP methods, and multipart parameter names (and is REST API or CLI expected, or auth required)? | `NEEDS USER CONFIRMATION` | Stateless Spring Boot REST API (`POST` multipart upload) kept provisional in `API_DESIGN.md` (`NON-BLOCKING` for Phase 2) | Project tech stack specifies REST APIs; exact URI/auth not specified | Affects `controller`, Postman tests, and client contract (`FR-01`, `NFR-05`, `NFR-06`) | User confirms expected interface, routes, field names, and auth rules |
| **OQ-06** | What **evaluation criteria** and accuracy benchmarks will be used to judge the solution? | `NEEDS USER CONFIRMATION` | Verify JSON validity, zero fabrication, provenance accuracy, and unit/integration pass rates on representative fixtures (`NON-BLOCKING`) | `TESTING_STRATEGY.md` defines QA levels; no official scoring rubric in repo | Affects Phase 11 QA benchmarks and extractor tuning priorities (`NFR-09`) | User provides official evaluation rubric and/or sample tender fixtures |
| **OQ-07** | What are the **maximum file size**, **page count**, **latency**, and **concurrency** expectations? | `PROPOSED` | Externalize configurable max file size, max page limit, and OCR DPI in `application.yml` (`NON-BLOCKING`) | `NFR-01` and `NFR-04` identify configurable limits as open targets | Affects Spring multipart config, JVM memory strategy, and Phase 11 stress bounds (`FR-05`, `NFR-01`) | User confirms any official size/page/SLA constraints; otherwise use configurable defaults |
| **OQ-08** | Are **unit conversions** expected (e.g., converting GPM to `m³/h`), or only unit label standardization while preserving original values? | `PROPOSED` | Standardize unit notation labels (e.g., `m3/h` → `m³/h`) and always preserve original raw value + unit (`NON-BLOCKING`) | `ADR-010` and `RSK-T05` require zero distortion of original tender numbers | Affects `TextNormalizer` and pump parameter output model (`FR-15`) | User confirms whether mathematical unit conversion is desired or discouraged |
| **OQ-09** | Are **multilingual** tenders or **password-protected** PDFs in scope? | `PROPOSED` | English (`eng`) OCR baseline (`ASM-01`) and reject encrypted files with structured `422`/`400` error (`ASM-04`) (`NON-BLOCKING`) | `USER_WORKFLOWS.md` (`FAIL-07`) and `REQUIREMENTS.md` (`ASM-01`, `ASM-04`) | Affects Tesseract `tessdata` packaging and parser encryption handling (`NFR-02`, `FR-11`) | User confirms if non-English tenders or encrypted documents must be supported |

---

## 13. Related Phase 1 Documents

- [USER_WORKFLOWS.md](USER_WORKFLOWS.md) — Complete workflow definitions across normal, alternative, and failure paths.
- [INPUT_OUTPUT_SPECIFICATION.md](INPUT_OUTPUT_SPECIFICATION.md) — Input formats, complexity analysis, and provisional conceptual output models.
- [ACCEPTANCE_CRITERIA.md](ACCEPTANCE_CRITERIA.md) — Traceable, measurable acceptance criteria (`AC-*`) separated by MVP, enhancements, and spec-pending items.
- [RISK_REGISTER.md](RISK_REGISTER.md) — Technical and business risks.
- [DECISION_LOG.md](DECISION_LOG.md) — Architectural and governance decisions.
