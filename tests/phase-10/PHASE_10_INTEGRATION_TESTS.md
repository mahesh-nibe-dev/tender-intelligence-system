# Phase 10 End-to-End Integration Documentation

**Phase:** Phase 10 — System Integration (`TIS-013`)  
**Status:** `VERIFIED` (Provisional Contract Pending `TIS-002B`)  
**Last Updated:** 2026-12-06

---

## 1. Endpoint & Orchestration Flow

- **Endpoint:** `POST /api/v1/tenders/analyze` (`TenderAnalysisController`)
- **Consumes / Produces:** `multipart/form-data` (`file`) → `application/json` (`TenderExtractionResponse`, `schemaVersion = "provisional-1.0"`)
- **Orchestration Order (`TenderAnalysisService.analyzeTender`):**
  1. `DocumentParsingService.parseToParsedDocument(file)` — runs Phase 4 `FileValidationService`, selects `DocumentParser`, writes to isolated UUID temp file, parses PDF/XLSX/XLS (invoking `OcrService` per scanned page if enabled), and cleans temp file in `finally`.
  2. `TextNormalizationService.normalize(parsed)` — produces `NormalizedDocument` preserving `SourceLocation` and OCR origin.
  3. `PumpRequirementExtractionService.extract(normalized)` — produces `PumpExtractionResult`.
  4. `BiddingConditionExtractionService.extract(normalized)` — produces `BiddingConditionExtractionResult`.
  5. `StructuredJsonGenerationService.buildResponse(pumpResult, biddingResult)` — assembles `TenderExtractionResponse`, enforces Jakarta Bean Validation & domain provenance checks prior to serialization.

---

## 2. Error Handling Summary

| Scenario | Exception / Source | HTTP Status | ErrorCode |
|---|---|---|---|
| Missing file | `InvalidFileException` | `400 Bad Request` | `MISSING_FILE` |
| Empty file | `InvalidFileException` | `400 Bad Request` | `EMPTY_FILE` |
| Invalid filename / signature / MIME | `InvalidFileException` | `400 Bad Request` | `INVALID_FILENAME` / `INVALID_FILE_SIGNATURE` / `MIME_TYPE_MISMATCH` |
| Oversized file | `FileSizeExceededException` / `MaxUploadSizeExceededException` | `413 Payload Too Large` | `FILE_TOO_LARGE` |
| Unsupported format | `UnsupportedFileTypeException` | `415 Unsupported Media Type` | `UNSUPPORTED_FILE_TYPE` |
| Corrupt / encrypted / over-limit file | `CorruptedDocumentException` / `EncryptedDocumentException` / `DocumentParsingException` | `422 Unprocessable Entity` | `CORRUPTED_DOCUMENT` / `ENCRYPTED_DOCUMENT` / `DOCUMENT_PARSING_FAILED` |
| Scanned-only PDF with OCR unavailable | `OcrUnavailableException` | `503 Service Unavailable` | `OCR_ENGINE_UNAVAILABLE` |
| Mixed PDF with OCR unavailable | Preserved `PARTIAL_SUCCESS` + warning | `200 OK` | N/A |
| Validation / serialization / internal failure | `OutputValidationException` / `OcrProcessingException` / `Exception` | `500 Internal Server Error` | `OUTPUT_VALIDATION_FAILED` / `JSON_SERIALIZATION_FAILED` / `OCR_PROCESSING_FAILED` / `INTERNAL_SERVER_ERROR` |

---

## 3. Known Limitations

- Official Challenge 2 JSON schema and endpoint path remain unconfirmed (`TIS-002B` `BLOCKED`).
- Live host Tesseract OCR execution (`TIS-008`) remains unverified on this machine because Tesseract is not installed locally; mixed-PDF graceful degradation and unavailable-OCR `503` mapping are verified.

---

## 4. Test Cases & Actual Results

- **`TenderAnalysisServiceTest` (3/3 passed):** PDF/XLSX/XLS orchestration, strict `InOrder` verification, `NormalizedDocument` & extraction result handoff, `PARTIAL_SUCCESS`/missing/ambiguous/conflicting preservation, exception propagation, and `verifyNoInteractions` after failures.
- **`TenderAnalysisControllerTest` (2/2 passed):** Valid PDF/XLSX/XLS `MockMvc` requests plus `400`/`413`/`415`/`422`/`503`/`500` error mapping via `GlobalExceptionHandler`.
- **`TenderAnalysisIntegrationTest` (4/4 passed):** Full end-to-end synthetic PDF (precision `150.00`, `007.50`, `15-85`, `5,00,000`, `0.50`, page provenance), `.xlsx` & `.xls` (sheet/row/col/cell provenance), mixed PDF `PARTIAL_SUCCESS` + empty valid PDF `200 OK`, invalid fixtures (`EMPTY_FILE`, `UNSUPPORTED_FILE_TYPE`, `INVALID_FILE_SIGNATURE`, `CORRUPTED_DOCUMENT`), and clean temp directory verification.
- **`TenderIntelligenceApplicationTests` (2/2 passed):** Asserts `TenderAnalysisService` and `TenderAnalysisController` Spring context wiring.
- **Full Regression Suite (`mvn clean test` & `mvn clean package`):** **106/106 tests passed** (`Failures: 0, Errors: 0, Skipped: 0`).
