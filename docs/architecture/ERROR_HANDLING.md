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

| Category | Exception Class | Trigger Condition | HTTP Status | Implementation Status |
|---|---|---|---|---|
| **Invalid Files** | `InvalidFileException` (`MISSING_FILE`, `EMPTY_FILE`, `INVALID_FILENAME`, `INVALID_FILE_SIGNATURE`, `MIME_TYPE_MISMATCH`) & Spring `MissingServletRequestPartException` / `MultipartException` | Missing `file` part, `0`-byte upload, blank/path-traversal filename, signature mismatch/invalid container, or contradictory MIME type | `400 Bad Request` | **Implemented (Phase 4)** |
| **Oversized Upload** | `FileSizeExceededException` & Spring `MaxUploadSizeExceededException` | Upload exceeds `tis.upload.max-file-size-bytes` or `spring.servlet.multipart.max-file-size` (`OQ-07`) | `413 Payload Too Large` | **Implemented (Phase 4)** |
| **Unsupported Formats** | `UnsupportedFileTypeException` (`UNSUPPORTED_FILE_TYPE`) & `HttpMediaTypeNotSupportedException` | Disallowed/missing extension or non-multipart content type | `415 Unsupported Media Type` | **Implemented (Phase 4)** |
| **Not Found / Method** | `NoHandlerFoundException`, `NoResourceFoundException`, `HttpRequestMethodNotSupportedException` | Unknown endpoint (`404`) or unsupported HTTP method (`405`) | `404` / `405` | **Implemented (Phase 3)** |
| **Corrupted / Encrypted Files** | `CorruptedDocumentException`, `EncryptedDocumentException`, `DocumentParsingException` | Truncated PDF, broken OOXML/OLE2 stream, password-protected file, or PDF page limit exceeded | `422 Unprocessable Entity` | **Implemented (Phase 5)** |
| **OCR Failures** | `OcrUnavailableException` (`503`), `OcrProcessingException` (`500`) | Missing Tesseract/`tessdata` on scanned PDF (`503`), or oversized image/OCR timeout/exit failure (`500`) | `503` / `500` | **Implemented (Phase 5)** |
| **Extraction / Output Validation** | `ExtractionException`, `OutputValidationException` | Extractor runtime fault or Jakarta DTO validation failure | `500` | *Planned (Phases 7–9)* |
| **Fallback / Unhandled** | `Exception` (catch-all handler) | Any uncaught runtime exception | `500 Internal Server Error` | **Implemented (Phase 3)** |

---

## 3. Operational & Security Rules

1. **Deterministic Temp Cleanup (`FR-02`):** `TenderProcessingService` wraps all temp-file operations in `try/finally` so even `422`/`500` failures leave zero orphaned files on disk.
2. **No Information Leakage (`NFR-05`):**
   - Never expose Java stack traces, internal temp directory paths, or Tesseract host paths in HTTP responses.
   - Never log full extracted tender text or customer commercial figures in exception logs.
3. **Graceful Domain Degradation vs. Hard Failure:**
   - Missing or conflicting tender fields inside a **valid, readable** document are **not** errors (`WF-06`, `WF-07`); they return `200 OK` with explicit `MISSING`/`CONFLICTING` status and warnings.
   - Only unreadable containers, missing inputs, invalid formats, OCR engine unavailability, or broken output contracts trigger error responses.
