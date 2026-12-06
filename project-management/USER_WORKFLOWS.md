# User Workflows: Tender Intelligence System (TIS)

**Document Status:** Complete with Documented Assumptions (Exact API Route & Batch Semantics Pending `OQ-04`/`OQ-05`)  
**Last Updated:** 2026-12-06  
**Linked Specification:** [REQUIREMENTS.md](REQUIREMENTS.md)

---

## 1. End-to-End Pipeline Overview

```text
Sales Engineer ─▶ Upload Tender ─▶ Validate Document ─▶ Extract Content ─▶ Identify Pump Requirements ─▶ Identify Bid Conditions ─▶ Validate Results ─▶ Generate Structured Output
```

---

## 2. Detailed Workflows (13 Scenarios)

### WF-01: Normal Document-Processing Workflow
- **Actor:** Sales Engineer (Pump Manufacturer)
- **Preconditions:** Application is running; request conforms to multipart upload contract (exact route pending `OQ-05`); uploaded tender is readable and within configurable size/page limits (`OQ-07`).
- **Input:** Valid tender document (`.pdf`, `.xlsx`, `.xls`, or scanned PDF).
- **Main Flow:**
  1. Sales Engineer uploads the tender file to the processing endpoint.
  2. System validates multipart presence, non-zero size, max size, and extension/magic-byte signature, then writes bytes to an isolated UUID temp file (`FR-01`–`FR-06`).
  3. Format router inspects the container and routes to PDFBox, Apache POI, or PDFBox + Tesseract OCR (`FR-04`, `FR-07`, `FR-09`, `FR-11`).
  4. Text normalizer cleans whitespace/encoding and standardizes unit labels while preserving raw numbers (`FR-14`, `FR-15`).
  5. Pump extractor identifies pump item(s) and extracts technical parameters with source provenance (`FR-17`–`FR-19`).
  6. Bid extractor identifies and categorizes bidding conditions with source provenance (`FR-20`–`FR-21`).
  7. Output validator executes Jakarta Validation and domain integrity checks (`FR-23`).
  8. Jackson serializes the validated DTO to structured JSON; `finally` deletes the temp file (`FR-02`, `FR-25`).
- **Alternative Flow:** Branches into `WF-02`, `WF-03`, `WF-04`, `WF-05`, `WF-06`, or `WF-07` depending on file type and tender content.
- **Expected Output:** HTTP `200 OK` with structured JSON containing pump technical requirements, bidding conditions, and source references (schema pending `OQ-02`).
- **Error Handling:** Any boundary, parsing, OCR, or validation error triggers `WF-08`–`WF-13`, guarantees temp file deletion, and returns standardized error JSON (`FR-27`).

---

### WF-02: Text-Based PDF Processing
- **Actor:** Sales Engineer
- **Preconditions:** Uploaded file passes `.pdf` extension and `%PDF-` signature validation; PDF contains selectable text layers.
- **Input:** Single or multi-page native text PDF document.
- **Main Flow:**
  1. System opens the temp PDF via Apache PDFBox.
  2. System checks text density per page and confirms selectable text exists (`FR-04`).
  3. PDFBox extracts text page-by-page (`1..N`) retaining document name and page number (`FR-07`).
  4. Extracted segments enter normalization, pump extraction, bid extraction, validation, and JSON serialization.
- **Alternative Flow:** If some pages lack selectable text (mixed PDF), those specific pages invoke OCR (`WF-04`) and merge back in page order `1..N`.
- **Expected Output:** HTTP `200 OK` structured JSON with page-level provenance (`pageNumber`).
- **Error Handling:** Corrupt PDF stream routes to `WF-09`; encrypted PDF returns `422`/`400` (`ENCRYPTED_DOCUMENT_UNSUPPORTED`, pending `OQ-09`); temp file deleted in `finally`.

---

### WF-03: Excel Processing (`.xlsx` / `.xls`)
- **Actor:** Sales Engineer
- **Preconditions:** Uploaded file passes `.xlsx` (OOXML `PK`) or `.xls` (OLE2) validation.
- **Input:** Single or multi-sheet Excel tender workbook (e.g., pump schedule, BOQ, compliance sheet).
- **Main Flow:**
  1. Apache POI (`XSSF` for `.xlsx`, `HSSF` for `.xls`) opens the workbook without executing macros (`NFR-05`).
  2. Parser iterates visible sheets, rows, and non-empty cells (`FR-09`), resolving formula cached/display values safely.
  3. Each cell/row retains `sheetName`, `rowIndex`, and `cellReference`.
  4. Content passes through normalization, pump/bid extraction, validation, and JSON output.
- **Alternative Flow:** Blank sheets are skipped with an optional informational warning; merged header cells propagate context if `FR-10` is enabled.
- **Expected Output:** HTTP `200 OK` structured JSON with sheet/row/cell provenance.
- **Error Handling:** Corrupt workbook structure routes to `WF-09`; password-protected workbook returns structured error (`422`/`400`); temp file cleaned up.

---

### WF-04: Scanned PDF Processing
- **Actor:** Sales Engineer
- **Preconditions:** Uploaded PDF passes validation; Tesseract OCR runtime and configured `tessdata` (`eng` baseline per `ASM-01`) are available.
- **Input:** Scanned or image-based PDF (no selectable text layer).
- **Main Flow:**
  1. PDFBox detects zero or below-threshold extractable characters on page(s) (`FR-04`).
  2. PDFBox renders each scanned page into an image at configurable DPI (`FR-11`).
  3. Tesseract OCR extracts text per rendered page while tagging `pageNumber`.
  4. Extracted OCR text enters normalization, pump/bid extraction, validation, and JSON serialization.
- **Alternative Flow:** Optional image preprocessing (`FR-13`) runs prior to Tesseract if enabled; low-contrast/noisy warnings may be recorded (`FR-24`).
- **Expected Output:** HTTP `200 OK` structured JSON with page-indexed extractions and optional OCR warnings.
- **Error Handling:** Missing OCR engine/tessdata routes to `WF-11`; unreadable blank scan returns empty collections with warning or `422` (policy finalized in Phase 2/spec review).

---

### WF-05: Multiple Pumps in One Tender
- **Actor:** Sales Engineer
- **Preconditions:** Valid tender document describes 2 or more distinct pump units/line items (e.g., `P-101`, `P-102`, or separate Excel rows/sheets).
- **Input:** Multi-pump datasheet PDF, multi-row Excel pump schedule, or multi-section tender.
- **Main Flow:**
  1. Content extraction preserves page/sheet/table boundaries.
  2. Pump extractor identifies pump boundary markers (tag numbers, item IDs, table columns/rows, section headers) (`FR-18`).
  3. Technical parameters (flow, head, pressure, power, materials, operating conditions) are bound strictly to their respective pump entry.
  4. Shared tender-wide bidding conditions are extracted separately and linked at tender level.
- **Alternative Flow:** If one pump is missing specific fields while another has them, only stated fields are populated per pump (`WF-06`).
- **Expected Output:** HTTP `200 OK` structured JSON containing distinct entries for each pump item without parameter cross-contamination.
- **Error Handling:** If pump boundaries are ambiguous, record ambiguity metadata/warning (`FR-24`) rather than merging unrelated specs silently.

---

### WF-06: Missing Information
- **Actor:** Sales Engineer
- **Preconditions:** Tender document is valid and readable, but omits one or more pump parameters (e.g., motor power not specified) or bidding conditions (e.g., no financial turnover clause).
- **Input:** Partial or sparse tender document (or readable non-tender document with zero matches).
- **Main Flow:**
  1. Parsers and normalizers extract all available content.
  2. Pump and bid extractors populate every discoverable field.
  3. Absent fields remain explicitly unset/`null`/empty per schema (`FR-19`, `FR-26`); no default values are invented.
  4. Output passes Jakarta Validation and serializes cleanly.
- **Alternative Flow:** If zero pumps and zero bidding conditions exist in a valid readable file, empty lists/null fields are returned with `200 OK` (`FR-26`).
- **Expected Output:** HTTP `200 OK` structured JSON with partial data and explicit missing markers (and optional warning if `FR-24` enabled).
- **Error Handling:** Missing tender fields are valid domain data, not an application error; validation only fails on structural DTO corruption (`WF-13`).

---

### WF-07: Conflicting Information
- **Actor:** Sales Engineer
- **Preconditions:** A tender states conflicting values for the same parameter or condition across locations (e.g., flow rate `120 m³/h` on Page 3 datasheet vs. `150 m³/h` on Page 18 addendum, or conflicting deadlines).
- **Input:** Tender document containing contradictory values across pages, tables, or sheets.
- **Main Flow:**
  1. Extraction preserves every candidate value along with its exact source reference (`page`, `sheet/row`).
  2. Conflict detector flags multiple distinct candidate values for a single-valued field.
  3. System avoids silently discarding one value or averaging numbers (`NFR-08`).
- **Alternative Flow:** Exact conflict representation in JSON (array of candidates vs. primary + conflict warning) will follow Challenge 2 schema confirmation (`OQ-02`).
- **Expected Output:** HTTP `200 OK` JSON surfacing the conflict/ambiguity and preserving both source references.
- **Error Handling:** Conflicts do not crash processing; surfaced via ambiguity/warning state until human Sales Engineer review.

---

### WF-08: Unsupported Document
- **Actor:** Sales Engineer
- **Preconditions:** Application boundary validation (`FR-03`, `FR-05`) is active.
- **Input:** Disallowed format (e.g., `.exe`, `.mp4`, `.docx` if unconfirmed) or a non-PDF/non-Excel file renamed with a `.pdf`/`.xlsx` extension.
- **Main Flow:**
  1. Controller receives multipart upload.
  2. File validator checks extension allow-list and inspects magic bytes/container signature (`FR-03`).
  3. Mismatch or disallowed format is rejected immediately before invoking any parser.
- **Alternative Flow:** None.
- **Expected Output:** HTTP `415 Unsupported Media Type` (or `400 Bad Request`) with structured error JSON (`UNSUPPORTED_FILE_TYPE`), no temp file retained.
- **Error Handling:** Handled centrally by `@RestControllerAdvice` (`FR-27`).

---

### WF-09: Corrupted Document
- **Actor:** Sales Engineer
- **Preconditions:** File passes initial magic-byte header check (e.g., starts with `%PDF-` or `PK`), so it enters parsing.
- **Input:** Truncated PDF, malformed OOXML zip entries, or damaged binary `.xls` stream.
- **Main Flow:**
  1. System writes temp file and invokes PDFBox or Apache POI.
  2. Parser throws a container/IO corruption exception (`IOException` / POI exception).
  3. Service catches parser exception, wraps it in a domain `DocumentParsingException`, and deletes temp file in `finally`.
- **Alternative Flow:** None.
- **Expected Output:** HTTP `422 Unprocessable Entity` (or `400 Bad Request`) with structured error JSON (`CORRUPTED_DOCUMENT`).
- **Error Handling:** Exception logged safely without dumping binary/file contents; temp storage verified clean (`FR-02`, `FR-27`).

---

### WF-10: Empty Document
- **Actor:** Sales Engineer
- **Preconditions:** Endpoint receives a file upload or missing file part.
- **Input:** Either (a) missing multipart file part, (b) `0`-byte file, or (c) structurally valid PDF/Excel containing zero characters/cells.
- **Main Flow:**
  1. For (a) missing part or (b) `0`-byte file: Boundary validator rejects immediately before temp storage/parsing (`FR-05`).
  2. For (c) readable empty-content PDF/Excel: Parser extracts 0 text segments; extractors return empty collections (`WF-06`).
- **Alternative Flow:** Blank scanned PDFs with zero OCR text follow `FAIL-08` policy (empty response with warning or `422`, pending Phase 2 confirmation).
- **Expected Output:** `400 Bad Request` (`MISSING_FILE` / `EMPTY_FILE`) for (a)/(b); `200 OK` with empty extraction collections (or spec-defined behavior) for (c).
- **Error Handling:** Consistent JSON error DTO for rejected boundary inputs; clean temp cleanup in all paths.

---

### WF-11: OCR Failure
- **Actor:** Sales Engineer
- **Preconditions:** Scanned PDF triggers Tesseract OCR (`FR-11`).
- **Input:** Scanned PDF when (a) Tesseract binary/`tessdata` is missing/misconfigured, or (b) OCR execution times out/errors on a malformed raster page.
- **Main Flow:**
  1. PDFBox renders page image and invokes Tesseract OCR adapter.
  2. OCR adapter encounters native process failure, missing `tessdata`, or runtime exception.
  3. Service catches OCR exception, cleans up temp files and temporary rendered images in `finally`, and delegates to `GlobalExceptionHandler`.
- **Alternative Flow:** In a mixed PDF, if one page fails OCR unexpectedly vs. whole-engine unavailable: missing binary fails fast with `500`; single-page unreadable image may emit partial warning (`FR-24`) if configured.
- **Expected Output:** HTTP `500 Internal Server Error` with structured error JSON (`OCR_PROCESSING_FAILED` / `OCR_ENGINE_UNAVAILABLE`) without leaking host filesystem paths.
- **Error Handling:** Logged as operational diagnostic error; zero temp files or image buffers leaked.

---

### WF-12: Extraction Failure
- **Actor:** Sales Engineer
- **Preconditions:** Document parsed and normalized successfully, then passed to pump/bid extractors.
- **Input:** Unexpected internal extraction runtime error (e.g., regex/table parser unexpected state) or zero-extractable structure.
- **Main Flow:**
  1. Pump or bid extractor encounters an unexpected domain/runtime exception during clause or table parsing.
  2. Service catches the error, ensures temp file cleanup in `finally`, and avoids returning corrupted/partial-corrupt JSON silently.
- **Alternative Flow:** If the tender simply has no recognizable pump/bid terms (no runtime error), flow follows `WF-06` (returns `200 OK` with empty collections) rather than failing.
- **Expected Output:** HTTP `500 Internal Server Error` with structured error JSON (`EXTRACTION_FAILED`).
- **Error Handling:** Centralized handler prevents stack trace exposure; logs correlation/error code safely (`NFR-05`, `FR-27`).

---

### WF-13: Output Validation Failure
- **Actor:** Sales Engineer
- **Preconditions:** Extraction finishes and populates the response DTO; `OutputValidator` executes Jakarta Validation prior to Jackson serialization (`FR-23`).
- **Input:** Internal DTO violating a required schema constraint (e.g., null required top-level wrapper, invalid enum/format).
- **Main Flow:**
  1. Service passes assembled response DTO to Jakarta `Validator`.
  2. Constraint violation(s) are detected before returning HTTP response.
  3. Service aborts JSON emission and throws `OutputValidationException`.
  4. `GlobalExceptionHandler` maps it to a structured error response and `finally` cleans temp files.
- **Alternative Flow:** None (invalid schema output must never be returned to the client).
- **Expected Output:** HTTP `500 Internal Server Error` with structured error JSON (`OUTPUT_VALIDATION_FAILED`).
- **Error Handling:** Violation details logged internally for debugging without exposing sensitive tender text.
