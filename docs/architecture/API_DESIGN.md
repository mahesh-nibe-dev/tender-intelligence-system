# API Design: Tender Intelligence System (TIS)

**Status:** **PROVISIONAL** — Endpoint URIs, Batch Semantics, and Output JSON Schema Await Official Challenge 2 Confirmation (`OQ-01`, `OQ-02`, `OQ-04`, `OQ-05`)  
**Last Updated:** 2026-12-06

> [!CAUTION]
> **Do Not Freeze Contracts Prematurely:** All endpoint paths, multipart parameter names, response keys, and status enums below are **provisional proposals** for Phase 2 architecture alignment. They must be reconciled against the official **Analyzer Technologies Challenge 2** specification (`TIS-002B`) before locking Phase 03/09 DTOs.

---

## 1. Proposed Endpoints Summary (Provisional)

| Endpoint (Provisional) | Method | Purpose | Status |
|---|---|---|---|
| `/api/v1/tenders/analyze` | `POST` | Upload a tender document and return extracted pump requirements and bidding conditions as JSON | `PROVISIONAL` (`OQ-04`, `OQ-05`) |
| `/api/v1/health` | `GET` | Lightweight service readiness and OCR configuration status check | `PROPOSED` (`FR-28`) |

---

## 2. Endpoint Specifications (Provisional)

### 2.1 `POST /api/v1/tenders/analyze` *(Provisional)*

- **Purpose:** Accept a tender document (`.pdf`, `.xlsx`, `.xls`, or scanned PDF), run parsing, normalization, and domain extraction, and return structured JSON.
- **HTTP Method:** `POST`
- **Content-Type:** `multipart/form-data`
- **Request (Provisional):**
  - Form field `file` (`MultipartFile`, required): Tender document binary. *(Note: If `OQ-04` confirms multi-file tender bundles, controller signature can extend cleanly to `List<MultipartFile>` or add a batch endpoint without rewriting `parser`/`extractor`.)*
- **Validation Rules (`FileValidator`):**
  - `file` must be present and `size > 0` (`400 Bad Request`).
  - `size <= tis.upload.max-file-size` (`413 Payload Too Large`; exact limit pending `OQ-07`).
  - Extension and magic bytes must match an allowed format (`415 Unsupported Media Type`).
- **Response (`200 OK`, `application/json` — Provisional Conceptual Structure Only, NOT Official Schema):**
  - Returns validated JSON representing:
    - Document & processing metadata (`documentName`, `detectedFormat`, `processingStatus`, `warnings`)
    - Extracted `pumps` list (per-pump technical parameters with raw value, unit, status, and `sourceReference`)
    - Extracted `biddingConditions` list (categorized clauses with `sourceReference`)
  - *Exact field names, nesting, unit structure, and null conventions remain pending `OQ-02`.*
- **Error Scenarios:**

| Scenario | Error Code (Provisional) | HTTP Status |
|---|---|---|
| Missing `file` part or empty (`0`-byte) upload | `MISSING_FILE` / `EMPTY_FILE` | `400 Bad Request` |
| Unsupported extension or spoofed magic bytes | `UNSUPPORTED_FILE_TYPE` | `415 Unsupported Media Type` |
| Exceeds configured max upload size | `FILE_TOO_LARGE` | `413 Payload Too Large` |
| Corrupted or password-protected PDF/Excel | `CORRUPTED_DOCUMENT` / `ENCRYPTED_DOCUMENT` | `422 Unprocessable Entity` |
| Tesseract OCR binary/`tessdata` unavailable or OCR failure | `OCR_ENGINE_UNAVAILABLE` / `OCR_FAILED` | `500 Internal Server Error` |
| Internal extraction or Jakarta output validation failure | `EXTRACTION_FAILED` / `OUTPUT_VALIDATION_FAILED` | `500 Internal Server Error` |

---

### 2.2 `GET /api/v1/health` *(Proposed Operational Endpoint)*

- **Purpose:** Verify Spring Boot application startup, readiness, and optional Tesseract OCR availability during Phase 03+ verification and demos.
- **HTTP Method:** `GET`
- **Request:** No parameters or request body.
- **Response (`200 OK`, `application/json` — Provisional):**
  - `{ "status": "UP", "service": "tender-intelligence-system", "ocrConfigured": true|false }`
- **Validation:** None required.
- **Error Scenarios:** Service unavailable if Spring context fails startup (`503`/`500`).

---

## 3. Standardized Error Response Contract (Provisional)

Every failed API call routes through `GlobalExceptionHandler` (`@RestControllerAdvice`) to return consistent UTF-8 JSON (`ErrorResponseDto`, exact field names pending `OQ-05`):
- `timestamp` (ISO-8601 UTC)
- `status` (HTTP status integer)
- `errorCode` (machine-readable TIS error code)
- `message` (safe, user-readable explanation; never includes stack traces, host filesystem paths, or raw tender text)
- `path` (request URI)
