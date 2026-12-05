# Acceptance Criteria: Tender Intelligence System (TIS)

**Document Status:** Phase 1 Baseline — Pending Official Challenge 2 Schema & SLA Confirmation  
**Last Updated:** 2026-12-06  
**Linked Specification:** [REQUIREMENTS.md](file:///c:/Users/Mahesh/Desktop/Tender%20Intelligence%20System/project-management/REQUIREMENTS.md)

> [!IMPORTANT]
> Criteria marked `[CONFIRMATION REQUIRED]` define verifiable behavior structurally, while exact field names, HTTP routes, or numerical thresholds must be confirmed against the official **Analyzer Technologies Challenge 2** specification before Phase 03/04 implementation.

---

## 1. Functional Acceptance Criteria Matrix

| Req ID | Scenario / Condition | Verifiable Acceptance Criteria | Confirmation Status |
|---|---|---|---|
| **FR-01** | Valid multipart tender upload | Submitting a supported `.pdf`, `.xlsx`, or `.xls` via the upload endpoint returns HTTP `200 OK` with `Content-Type: application/json` and a valid JSON body. | Route/field names `[CONFIRMATION REQUIRED]` |
| **FR-01** | Missing file parameter | Submitting a multipart request with no `file` part returns HTTP `400 Bad Request` with structured error JSON. | Confirmed Baseline |
| **FR-02** | Temp file security & cleanup | Uploaded file bytes are written only under the configured temporary working directory using a generated UUID name; after both successful and failed requests, zero temporary files remain in that directory. | Confirmed Baseline |
| **FR-03** | Spoofed file extension | Uploading a plain-text or executable file renamed to `.pdf` or `.xlsx` fails magic-byte/container verification and returns HTTP `400`/`415` without invoking parsers. | Confirmed Baseline |
| **FR-04** | Text PDF vs. Scanned PDF routing | A native text PDF routes to PDFBox text extraction without invoking OCR; an image-only PDF with zero/negligible extractable text routes to Tesseract OCR; a mixed PDF invokes OCR only on image-only pages. | Confirmed Baseline |
| **FR-05** | Empty (`0`-byte) upload | Uploading a `0`-byte file returns HTTP `400 Bad Request` with a clear validation message (`EMPTY_FILE`). | Confirmed Baseline |
| **FR-05** | Oversized file upload | Uploading a file exceeding the configured max size returns HTTP `413 Payload Too Large` without exhausting JVM heap. | Max MB threshold `[CONFIRMATION REQUIRED]` |
| **FR-05** | Unsupported format upload | Uploading an unsupported extension/type (e.g., `.exe`, `.mp4`, or unapproved format) returns HTTP `415 Unsupported Media Type` (or `400`). | Exact supported list `[CONFIRMATION REQUIRED]` |
| **FR-06** | Path traversal filename | Uploading a file named `../../evil.pdf` or `C:\temp\a.pdf` never writes outside the controlled temp directory and sanitizes the filename in metadata/logs. | Confirmed Baseline |
| **FR-06** | Corrupted PDF or Excel container | Uploading a truncated or corrupt `.pdf`/`.xlsx`/`.xls` returns HTTP `422 Unprocessable Entity` (or `400`) with a structured error payload and zero unhandled exceptions. | Confirmed Baseline |
| **FR-07** | Multi-page text PDF parsing | A 5-page text PDF yields extracted text segments for pages 1–5 with each segment retaining its exact page number (`1..5`). | Confirmed Baseline |
| **FR-08** | Layout-preserving PDF tables | Key-value and tabular pump parameters across PDF columns remain associated with their row labels after extraction. | Proposed Enhancement |
| **FR-09** | Multi-sheet `.xlsx` & `.xls` parsing | Both `.xlsx` and `.xls` workbooks with 2+ sheets extract text/cell values per sheet, evaluate formula values cleanly, and tag provenance (`sheetName`, `rowNumber`, `cellRef`). | Confirmed Baseline |
| **FR-10** | Merged cells in Excel | Merged header/category cells in pump schedules propagate context to associated rows rather than producing orphaned blanks. | Proposed Enhancement |
| **FR-11** | Scanned PDF OCR parsing | A scanned PDF produces extracted text tagged by page number via Tesseract OCR; if Tesseract binary/tessdata is unavailable, a clear `500` configuration error is returned without crashing. | Confirmed Baseline |
| **FR-12** | Standalone image upload | If confirmed in Challenge 2 brief, `.png`/`.jpg`/`.tiff` files process via OCR identically to scanned PDF pages. | `[CONFIRMATION REQUIRED]` |
| **FR-13** | OCR image preprocessing | Preprocessing improves or preserves digit/text accuracy on low-contrast scanned fixtures without corrupting numbers. | Proposed Enhancement |
| **FR-14** | Whitespace & encoding normalization | Irregular newlines, tabs, multiple spaces, and common Unicode symbols (`m³`, `°C`) are normalized cleanly while preserving logical line/section breaks. | Confirmed Baseline |
| **FR-15** | Numeric & unit integrity | Values like `125.5 m3/h`, `45.0 m`, `16 bar`, `15–20 °C` retain exact digits and decimals after normalization; raw values/units remain traceable. | Confirmed Baseline |
| **FR-16** | Logical section segmentation | Technical specification blocks and commercial/bidding blocks are separated into logical sections before extraction. | Proposed Enhancement |
| **FR-17** | Pump technical parameter extraction | Given a tender containing pump specs (type, flow rate, head, pressure, motor power, materials, operating conditions), extracted values match the document's ground truth. | Canonical field list `[CONFIRMATION REQUIRED]` |
| **FR-18** | Multi-pump disambiguation | Given a tender specifying multiple pumps (e.g., `P-101` and `P-102`), the output contains separate pump objects/entries with parameters accurately linked to each pump. | Confirmed Baseline |
| **FR-19** | Missing/ambiguous pump fields | When a parameter (e.g., `motorPower`) is absent in the tender, the output marks it missing/`null` (per schema) and never invents a default value. | Missing marker `[CONFIRMATION REQUIRED]` |
| **FR-20** | Bidding condition extraction | Given a tender with eligibility, financial criteria, experience, certifications, deadlines, technical qualifications, and mandatory documents, all present categories are extracted accurately. | Exact categories `[CONFIRMATION REQUIRED]` |
| **FR-21** | Source provenance preservation | Every extracted pump parameter/object and bidding condition retains a verifiable reference to its source (file, page, or sheet/row). | Provenance schema `[CONFIRMATION REQUIRED]` |
| **FR-22** | Critical bid blocker flags | Deadlines and mandatory compliance items are identifiable without altering original extracted clause wording. | Proposed Enhancement |
| **FR-23** | Output model validation | Output DTOs pass Jakarta Validation constraints prior to serialization; invalid internal states trigger controlled validation handling rather than malformed JSON. | Confirmed Baseline |
| **FR-24** | Partial extraction warnings | Unreadable pages or ambiguous units produce non-fatal warnings while still returning successfully extracted data. | Proposed Enhancement |
| **FR-25** | Challenge-compliant JSON output | Generated JSON passes JSON syntax parsing and conforms 100% to the official Challenge 2 JSON schema. | Official Schema `[CONFIRMATION REQUIRED]` |
| **FR-26** | Valid document with zero matches | Uploading a valid PDF/Excel containing irrelevant text (no pump specs or bid conditions) returns HTTP `200 OK` with empty collections/nulls per schema. | Confirmed Baseline |
| **FR-27** | Standardized error JSON | All `4xx`/`5xx` error responses share a consistent JSON error DTO containing status, error code, safe message, and timestamp, with no stack traces or raw file dumps. | Error schema `[CONFIRMATION REQUIRED]` |
| **FR-28** | Processing status & health endpoint | Health endpoint returns `200 OK`; extraction response conveys accurate processing status if included in schema. | Proposed Enhancement |

---

## 2. Non-Functional Acceptance Criteria

| Req ID | Verification Method | Acceptance Criteria |
|---|---|---|
| **NFR-01** | Integration benchmark (Phase 10/11) | Single-document processing completes within Challenge-approved latency without `OutOfMemoryError` *(numerical SLA: **OPEN QUESTION**)*. |
| **NFR-02** | Negative test suite (Phase 04/05/11) | 100% of tested corrupt, empty, and malformed inputs fail gracefully with structured errors and leave temp storage clean. |
| **NFR-03** | Architecture/code inspection (Phase 03–12) | Zero cyclic package dependencies; all configuration paths externalized in `application.yml`/properties. |
| **NFR-04** | Concurrency integration test (Phase 11) | Concurrent uploads of distinct files execute without cross-request data leakage or temp-file collisions. |
| **NFR-05** | Security negative tests & log audit | Path traversal payloads blocked; no uploaded macro execution; logs contain zero full tender text dumps or secrets. |
| **NFR-06** | Boundary API tests (Phase 04/11) | Missing parts, invalid headers, spoofed MIME types, and `maxSize + 1` byte payloads are rejected deterministically. |
| **NFR-07** | Exception handler unit/API tests | Every custom and unexpected exception maps to the standardized error DTO with appropriate HTTP status. |
| **NFR-08** | Extraction accuracy & unit tests | Numeric precision and provenance match input fixtures 100% with zero fabricated values. |
| **NFR-09** | Maven build (`mvn test` / `mvn verify`) | Automated JUnit 5 + Mockito + Spring Boot Test suites execute offline without manual setup (mocked OCR/unit tests) and achieve 100% pass rate. |
