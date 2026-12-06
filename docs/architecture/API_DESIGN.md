# API Design: Tender Intelligence System (TIS)

**Status:** Phase 10 End-to-End Analysis, Parsing, Upload & Health Endpoints Implemented (Provisional Contracts Pending `OQ-01`–`OQ-05`)

**Last Updated:** 2026-12-06

> [!IMPORTANT]
> `GET /api/v1/health` and `POST /api/v1/documents/upload` are implemented as clean, reversible Phase 3–4 foundations. Exact Challenge 2 extraction endpoint paths and the final extracted JSON schema remain provisional pending official specification review (`TIS-002B`).

---

## 1. Endpoints Summary

| Endpoint | Method | Purpose | Implementation Status |
|---|---|---|---|
| `/api/v1/health` | `GET` | Service readiness check returning status, application name, and timestamp | **Implemented (Phase 3)** |
| `/api/v1/documents/upload` | `POST` | Multipart tender upload, security/signature validation, and format metadata response | **Implemented (Phase 4 — Provisional Contract)** |
| `/api/v1/documents/parse` | `POST` | Multipart tender upload, validation, and raw text/cell extraction with source-location metadata | **Implemented (Phase 5 — Provisional Contract)** |
| `/api/v1/tenders/analyze` | `POST` | End-to-end validation, parsing (with OCR delegation), normalization, pump & bidding extraction returning provisional `TenderExtractionResponse` | **Implemented (Phase 10 — Provisional Pending `OQ-02`, `OQ-05`)** |

---

## 2. Implemented Endpoints

### 2.1 `POST /api/v1/documents/upload` *(Provisional Contract)*
- **Purpose:** Accept a tender file via `multipart/form-data`, validate size/filename/extension/signature/MIME, detect `DocumentFormat` (`PDF`, `XLSX`, `XLS`), and return validated metadata without parsing contents.
- **Request:** `Content-Type: multipart/form-data`, required form field `file`.
- **Success Response (`200 OK`, `application/json`):**
  ```json
  {
    "status": "SUCCESS",
    "message": "Document uploaded and validated successfully",
    "document": {
      "originalFileName": "tender.pdf",
      "format": "PDF",
      "sizeInBytes": 102400
    }
  }
  ```
- **Validation & Error Scenarios:**
  - Missing `file` part or `0`-byte file → `400 Bad Request` (`MISSING_FILE` / `EMPTY_FILE`)
  - Blank filename or path traversal (`..`, `/`, `\`, control chars) → `400 Bad Request` (`INVALID_FILENAME`)
  - Disallowed or missing extension → `415 Unsupported Media Type` (`UNSUPPORTED_FILE_TYPE`)
  - Extension/signature mismatch or invalid container → `400 Bad Request` (`INVALID_FILE_SIGNATURE`)
  - Explicit `Content-Type` contradiction → `400 Bad Request` (`MIME_TYPE_MISMATCH`)
  - Exceeds configurable max file size (`10MB` provisional default) → `413 Payload Too Large` (`FILE_TOO_LARGE`)

### 2.2 `POST /api/v1/documents/parse` *(Provisional Contract — Phase 5)*
- **Purpose:** Validate a tender document using Phase 4 rules and extract raw text/cell content with `SourceLocation` metadata (without pump/bid domain extraction).
- **Request:** `Content-Type: multipart/form-data`, required form field `file`.
- **Success Response (`200 OK`, `application/json`):**
  ```json
  {
    "documentName": "digital.pdf",
    "documentFormat": "PDF",
    "parsingStatus": "SUCCESS",
    "content": [
      {
        "text": "Pump capacity: 100 m3/hr",
        "source": { "pageNumber": 1 }
      }
    ],
    "warnings": []
  }
  ```
- **Error Scenarios:** Includes all `POST /api/v1/documents/upload` errors (`400`, `413`, `415`) plus `422 Unprocessable Entity` (`CORRUPTED_DOCUMENT`, `ENCRYPTED_DOCUMENT`, `DOCUMENT_PARSING_FAILED`), `503 Service Unavailable` (`OCR_ENGINE_UNAVAILABLE` when a scanned-only PDF is uploaded without Tesseract installed), and `500 Internal Server Error` (`OCR_PROCESSING_FAILED`).

### 2.3 `GET /api/v1/health`
- **Purpose:** Verify application startup and availability without exposing sensitive environment details.
- **Response (`200 OK`, `application/json`):**
  ```json
  {
    "status": "UP",
    "application": "tender-intelligence-system",
    "timestamp": "2026-12-06T04:29:29.458064400Z"
  }
  ```

### 2.4 `POST /api/v1/tenders/analyze` *(Provisional Contract — Phase 10)*
- **Purpose:** Execute the full end-to-end pipeline (`DocumentParsingService.parseToParsedDocument` → `TextNormalizationService.normalize` → `PumpRequirementExtractionService.extract` + `BiddingConditionExtractionService.extract` → `StructuredJsonGenerationService.buildResponse`) and return the unified provisional `TenderExtractionResponse` (`schemaVersion: "provisional-1.0"`).
- **Request:** `Content-Type: multipart/form-data`, required form field `file` (`.pdf`, `.xlsx`, `.xls`).
- **Success Response (`200 OK`, `application/json`):** Returns `TenderExtractionResponse` (`schemaVersion`, `document`, `extractionSummary`, `pumpRequirements`, `biddingConditions`, `biddingConditionsByCategory`, `missingBiddingCategories`, `unresolvedItems`, `warnings`). Mixed PDFs missing OCR retain `parsingStatus: "PARTIAL_SUCCESS"` with preserved warnings rather than failing.
- **Error Scenarios:** Controlled `ErrorResponseDto` responses via `GlobalExceptionHandler`: `400` (`MISSING_FILE`, `EMPTY_FILE`, `INVALID_FILENAME`, `INVALID_FILE_SIGNATURE`, `MIME_TYPE_MISMATCH`), `413` (`FILE_TOO_LARGE`), `415` (`UNSUPPORTED_FILE_TYPE`), `422` (`CORRUPTED_DOCUMENT`, `ENCRYPTED_DOCUMENT`, `DOCUMENT_PARSING_FAILED`), `503` (`OCR_ENGINE_UNAVAILABLE` on scanned-only PDF when OCR unavailable), `500` (`OCR_PROCESSING_FAILED`, `OUTPUT_VALIDATION_FAILED`, `JSON_SERIALIZATION_FAILED`, `INTERNAL_SERVER_ERROR`).

---

## 3. Standardized Error Response (`ErrorResponseDto`)

All `4xx`/`5xx` failures route through `GlobalExceptionHandler` (`@RestControllerAdvice`) returning:
- `timestamp` (ISO-8601 `Instant`)
- `status` (HTTP status code)
- `errorCode` (`ErrorCode` enum name)
- `message` (safe client message; no stack traces or internal paths)
- `path` (request URI)
