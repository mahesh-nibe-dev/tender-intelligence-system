# Error Handling Architecture: Tender Intelligence System (TIS)

**Status:** Phase 2 Architecture Design (Error JSON field names provisional pending `OQ-05`)  
**Last Updated:** 2026-12-06  
**Target Package:** `com.tis.tenderintelligence.exception`

---

## 1. Centralized Exception Architecture

All controller, service, validation, parser, OCR, and extractor failures funnel through a single `@RestControllerAdvice` (`GlobalExceptionHandler`) so clients always receive predictable JSON errors and temporary files are guaranteed to be deleted.

```mermaid
flowchart TD
    Req["Incoming Request / Pipeline Step"] --> TryBlock["try { Validate -> Store Temp -> Parse -> Extract -> Validate Output }"]
    TryBlock -->|"Success"| CleanupOk["finally { Delete Temp File }"] --> Resp200["200 OK JSON"]
    TryBlock -->|"Boundary / Format Error"| ClientEx["4xx TisException (400 / 413 / 415 / 422)"]
    TryBlock -->|"OCR / Parser / Extractor / Output DTO Error"| ServerEx["5xx TisException / RuntimeException"]
    ClientEx --> CleanupErr["finally { Delete Temp File }"]
    ServerEx --> CleanupErr
    CleanupErr --> Handler["GlobalExceptionHandler (@RestControllerAdvice)"]
    Handler --> SafeLog["Log errorCode + safe context (NO tender content, NO stack trace to client)"]
    Handler --> ErrorJson["Consistent ErrorResponseDto JSON"]
```

---

## 2. Exception Hierarchy (`TisException`)

All domain exceptions extend a common base `TisException` carrying an `ErrorCode` enum and target `HttpStatus`:

| Category | Exception Class (Planned) | Trigger Condition | HTTP Status |
|---|---|---|---|
| **Invalid Files** | `MissingFileException`, `EmptyFileException`, `InvalidFileException` | Missing multipart field, `0`-byte upload, invalid filename/state | `400 Bad Request` |
| **Oversized Upload** | `MaxUploadSizeExceededException` *(Spring)* / `FileTooLargeException` | Upload exceeds `tis.upload.max-file-size` (`OQ-07`) | `413 Payload Too Large` |
| **Unsupported Formats** | `UnsupportedFormatException` | Disallowed extension or magic-byte signature mismatch (`FR-03`) | `415 Unsupported Media Type` |
| **Corrupted / Encrypted Files** | `CorruptedDocumentException`, `EncryptedDocumentException` | Truncated PDF, broken OOXML/OLE2 stream, password-protected file | `422 Unprocessable Entity` |
| **Parsing Failures** | `DocumentParsingException` | Unexpected PDFBox / Apache POI read failure or exceeding page limit | `422` or `500` *(depending on input vs. internal fault)* |
| **OCR Failures** | `OcrUnavailableException`, `OcrProcessingException` | Missing native Tesseract binary/`tessdata` (`500`), or page raster/OCR failure | `500 Internal Server Error` |
| **Extraction Failures** | `ExtractionException` | Unexpected runtime failure during pump or bidding condition extraction | `500 Internal Server Error` |
| **Validation Failures** | `OutputValidationException` | Assembled `TenderAnalysisResponse` fails Jakarta Validation (`FR-23`) | `500 Internal Server Error` |
| **Fallback / Unhandled** | `Exception` (catch-all handler) | Any uncaught exception | `500 Internal Server Error` |

---

## 3. Operational & Security Rules

1. **Deterministic Temp Cleanup (`FR-02`):** `TenderProcessingService` wraps all temp-file operations in `try/finally` so even `422`/`500` failures leave zero orphaned files on disk.
2. **No Information Leakage (`NFR-05`):**
   - Never expose Java stack traces, internal temp directory paths, or Tesseract host paths in HTTP responses.
   - Never log full extracted tender text or customer commercial figures in exception logs.
3. **Graceful Domain Degradation vs. Hard Failure:**
   - Missing or conflicting tender fields inside a **valid, readable** document are **not** errors (`WF-06`, `WF-07`); they return `200 OK` with explicit `MISSING`/`CONFLICTING` status and warnings.
   - Only unreadable containers, missing inputs, invalid formats, OCR engine unavailability, or broken output contracts trigger error responses.
