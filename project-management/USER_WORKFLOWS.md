# User Workflows: Tender Intelligence System (TIS)

**Document Status:** Phase 1 Baseline — Exact API Route/Batch Semantics Pending Official Challenge 2 Specification  
**Last Updated:** 2026-12-06  
**Primary Actor:** Sales Engineer (Pump Manufacturer)

---

## 1. Primary End-to-End Workflow (Happy Path)

```text
[Sales Engineer]
      │
      ▼
1. Upload Tender          ──▶ Submits tender file via REST API (multipart upload)
      │
      ▼
2. Validate Document      ──▶ Checks non-empty, size limit, extension + magic bytes, sanitizes metadata, stores in isolated UUID temp path
      │
      ▼
3. Extract Content        ──▶ Routes to PDFBox (text PDF), Apache POI (Excel), or PDFBox+Tesseract (scanned PDF); normalizes text & retains source refs
      │
      ▼
4. Identify Pump Reqs     ──▶ Detects pump items, extracts technical parameters per pump, preserves units & source refs
      │
      ▼
5. Identify Bid Conds     ──▶ Detects & categorizes commercial/legal/eligibility/deadline conditions with source refs
      │
      ▼
6. Validate Results       ──▶ Runs domain & Jakarta Validation checks on assembled extraction models
      │
      ▼
7. Generate JSON Output   ──▶ Serializes validated structured JSON response + cleans up temp files
```

### Step-by-Step Narrative

| Step | Actor / Component | Action | Output / State |
|---|---|---|---|
| **1. Upload Tender** | Sales Engineer → API Controller | Uploads a tender document (`.pdf`, `.xlsx`, `.xls`, or scanned PDF) via HTTP `POST` *(exact URI awaiting Challenge 2 spec)*. | Raw multipart request received. |
| **2. Validate Document** | Validation Layer & Storage Service | Verifies file presence, `size > 0`, `size <= maxLimit`, safe metadata, and matching extension + magic-byte signature; writes bytes to an isolated UUID temp file. | Validated temp file handle ready for parsing. |
| **3. Extract Content** | Format Router, Parser & Normalizer | Detects format & text density; extracts text/tables with page or sheet/row/cell provenance; normalizes whitespace/encoding while keeping numbers intact. | Normalized document segments with source references. |
| **4. Identify Pump Requirements** | Pump Requirement Extractor | Identifies individual pumps (tags/line items/tables) and extracts parameters (pump type, flow rate, head, pressure, motor power, materials, operating conditions, etc.). | List of pump requirement models (missing fields marked explicitly). |
| **5. Identify Bid Conditions** | Bidding Condition Extractor | Extracts and categorizes eligibility, financial criteria, prior experience, certifications, deadlines, technical qualifications, and mandatory documents. | Categorized bidding condition models with source refs. |
| **6. Validate Results** | Output Validator | Executes Jakarta Validation and structural consistency checks on extracted domain/DTO objects. | Validated response DTO ready for serialization. |
| **7. Generate Structured Output** | Jackson Serializer & Cleanup | Serializes DTO to structured JSON (`200 OK`) and deterministically deletes temporary files inside `finally`. | Sales Engineer receives structured JSON; zero temp files left. |

---

## 2. Alternative Flows

### ALT-01: Scanned or Image-Based PDF Processing
- **Trigger:** Step 3 detects a valid `.pdf` file whose pages yield zero or negligible extractable text via PDFBox.
- **Flow:**
  1. System classifies the page(s)/document as scanned/image-based.
  2. PDFBox renders each scanned page into a raster image at configured DPI.
  3. Tesseract OCR extracts text per page, preserving page numbers.
  4. Flow rejoins Step 3 (Normalization) and proceeds normally through Steps 4–7.

### ALT-02: Mixed PDF (Text Pages + Scanned Pages)
- **Trigger:** A tender PDF contains selectable native text on commercial pages and embedded scanned datasheets on technical pages.
- **Flow:**
  1. System inspects extractable text density page-by-page.
  2. Native text pages use direct PDFBox text extraction; scanned pages fall back to Tesseract OCR.
  3. All extracted pages are merged in original page order (`1..N`) before normalization and extraction.

### ALT-03: Multi-Sheet Excel Workbook (`.xlsx` / `.xls`)
- **Trigger:** Sales Engineer uploads an Excel BOQ / pump schedule containing multiple worksheets (e.g., `Summary`, `Pump Schedule`, `Commercial Terms`).
- **Flow:**
  1. Apache POI iterates through all visible sheets, rows, and cells (evaluating cached/formula values safely).
  2. Each extracted row/cell retains `sheetName`, `rowIndex`, and `cellReference`.
  3. Flow proceeds to Steps 4–7 associating pumps per sheet/row.

### ALT-04: Multi-Pump Tender Document
- **Trigger:** A tender specifies multiple pumps (e.g., `P-101 Feed Pump`, `P-102 Booster Pump`, `P-201 Slurry Pump`).
- **Flow:**
  1. Step 4 detects pump boundaries (tags, item numbers, table columns/rows, or separate sections/sheets).
  2. Parameters are bound to each specific pump entry rather than merged together.
  3. Output JSON contains an array/collection of distinct pump entries.

### ALT-05: Partial or Missing Specifications (Graceful Degradation)
- **Trigger:** A valid tender omits certain parameters (e.g., motor power is not specified, or no financial criteria are stated).
- **Flow:**
  1. Extractors populate all discoverable fields and leave unstated parameters explicitly missing/`null` (never fabricated).
  2. Step 6 passes structural validation (since missing tender data is valid domain state).
  3. Step 7 returns `200 OK` with partial results (and optional extraction warnings if enabled by final schema).

---

## 3. Failure Scenarios & Error Handling

| ID | Failure Scenario | Trigger Point | Expected System Behavior | HTTP Status |
|---|---|---|---|---|
| **FAIL-01** | Missing file or empty multipart body | Step 1 / 2 | Reject immediately without creating temp file; return structured error JSON (`MISSING_FILE`). | `400 Bad Request` |
| **FAIL-02** | Zero-byte (`0` bytes) file | Step 2 | Reject at boundary validation; return structured error JSON (`EMPTY_FILE`). | `400 Bad Request` |
| **FAIL-03** | Unsupported extension or spoofed MIME/magic bytes | Step 2 | Reject after magic-byte check; return structured error JSON (`UNSUPPORTED_FILE_TYPE`). | `415 Unsupported Media Type` *(or `400`)* |
| **FAIL-04** | Oversized file exceeding configured limit | Step 1 / 2 | Reject via Spring multipart / validator bounds without buffering entire stream into heap; return structured error JSON (`FILE_TOO_LARGE`). | `413 Payload Too Large` |
| **FAIL-05** | Path traversal or illegal filename characters (`../`) | Step 2 | Strip/ignore user filename for disk storage (always use UUID temp name); log warning safely without exposing paths. | Continues safely *(or `400` if strict reject configured)* |
| **FAIL-06** | Corrupted or unreadable PDF / Excel file | Step 3 | Parser catches container corruption exception, cleans up temp file in `finally`, and returns structured error JSON (`CORRUPTED_DOCUMENT`). | `422 Unprocessable Entity` *(or `400`)* |
| **FAIL-07** | Password-protected / encrypted PDF or Excel | Step 3 | Parser detects encryption, cleans up temp file, and returns structured error JSON (`ENCRYPTED_DOCUMENT_UNSUPPORTED`). *(Pending confirmation: OQ-09).* | `422 Unprocessable Entity` *(or `400`)* |
| **FAIL-08** | Blank/unreadable scanned PDF (OCR yields no text) | Step 3 | Temp file cleaned up; either returns empty structured extraction result with warning or `422` unreadable error *(policy to confirm in Phase 2 / Challenge 2 spec)*. | `200 OK` (empty/warning) or `422` |
| **FAIL-09** | Tesseract OCR binary / `tessdata` unavailable | Step 3 | Catches OCR runtime/configuration failure, cleans up temp file, logs safe diagnostic error, and returns structured server error (`OCR_ENGINE_UNAVAILABLE`). | `500 Internal Server Error` |
| **FAIL-10** | Output DTO fails Jakarta Validation | Step 6 | Prevents invalid JSON emission, logs internal constraint violation safely, cleans temp file, and returns `500` structured error. | `500 Internal Server Error` |
