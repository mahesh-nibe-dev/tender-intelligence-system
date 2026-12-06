# Testing Architecture & Strategy: Tender Intelligence System (TIS)

**Last Updated:** 2026-12-06  
**Status:** Phase 2 Testing Architecture

---

## 1. Core Principles

1. **Executable Tests vs. Phase Evidence:** All executable Java tests live exclusively under `src/test/java/com/tis/tenderintelligence/` (starting Phase 03). Phase test plans and execution summaries live under `tests/phase-XX/` (`ADR-004`).
2. **Offline Determinism (`NFR-09`):** `mvn test` and `mvn verify` must execute reliably without network access or live external services; `OcrEngine` is mockable via Mockito for offline unit/integration tests.
3. **Zero Fabricated Results:** Tests are only marked `PASSED` after actual execution; unimplemented tests remain `NOT_IMPLEMENTED`.

---

## 2. Testing Architecture Pyramid

```mermaid
flowchart BT
    U["Unit Tests (JUnit 5 + Mockito): Normalizers, Validators, Helpers, Exceptions"]
    P["Parser Tests (PDFBox / POI / Mocked & Local OCR): Text PDF, XLSX, XLS, Scanned PDF"]
    E["Extractor Tests: Multi-Pump, Missing Values, Conflicts, Bid Conditions, Provenance"]
    C["Controller Tests (@WebMvcTest + MockMvc): Multipart Validation, HTTP Statuses, Error DTOs"]
    I["Integration Tests (@SpringBootTest): Full Context + Temp File Lifecycle + Cleanup"]
    E2E["End-to-End API Tests (MockMvc / Postman): Realistic Tender Fixtures -> Validated JSON"]

    U --> P --> E --> C --> I --> E2E
```

---

## 3. Test Layers & Responsibilities

| Test Layer | Target Package / Scope | Tools | Key Scenarios Covered |
|---|---|---|---|
| **1. Unit Testing** | `util`, `validation`, `exception`, `TextNormalizer`, `UnitNormalizer` | JUnit 5, Mockito | Whitespace/encoding cleanup, numeric precision preservation, magic-byte checks, path traversal sanitization, `GlobalExceptionHandler` mapping |
| **2. Parser Testing** | `PdfTextParser`, `ExcelDocumentParser`, `ScannedPdfOcrParser`, `DocumentParserRouter` | JUnit 5, Mockito, PDFBox/POI test fixtures | Multi-page PDFs, `.xlsx` & `.xls` multi-sheet formulas, blank sheets, text vs. scanned vs. mixed PDF routing, corrupt/encrypted file exceptions, provenance accuracy (`page`, `sheet`, `row`, `cell`) |
| **3. Extractor Testing** | `PumpRequirementExtractor`, `BiddingConditionExtractor` | JUnit 5 | Single & multi-pump separation (`FR-18`), missing fields never fabricated (`FR-19`), conflicting values (`WF-07`), bid condition categorization (`FR-20`), provenance retention (`FR-21`), zero-match documents (`FR-26`) |
| **4. Controller Testing** | `TenderController`, `HealthController` | `@WebMvcTest`, `MockMvc`, Mockito | Multipart upload contract, missing/empty/`413`/`415`/`422`/`500` error responses, standardized JSON error format, no stack trace leakage |
| **5. Integration Testing** | `TenderProcessingService`, `TempFileStorageService`, `OutputValidator` | `@SpringBootTest` | Full bean wiring, Jakarta Validation execution, UUID temp file creation & deterministic `finally` deletion on both success and failure, concurrent isolation |
| **6. End-to-End Testing** | Complete HTTP Request → JSON Response | `@SpringBootTest` + `MockMvc`, Postman | Realistic synthetic/approved tender documents (`.pdf`, `.xlsx`, `.xls`, scanned PDF) validated end-to-end against confirmed JSON schema (`OQ-02`) |

---

## 4. Mandatory Scenario Coverage Checklist

- Valid inputs (text PDF, `.xlsx`, `.xls`, scanned PDF, mixed PDF)
- Invalid & spoofed inputs (unsupported format, mismatched magic bytes, missing file part)
- Empty documents (`0`-byte file, blank PDF, blank Excel sheet)
- Corrupted & encrypted containers
- Unexpected formatting (multi-column tables, merged Excel cells, inconsistent units)
- Multiple pumps in a single tender
- Missing specifications, ambiguous values, and conflicting cross-page values
- Output JSON syntax & schema validity (once Challenge 2 schema is confirmed)

---

## 5. Implemented Phase 3–5 Test Suites (`src/test/java/`)

- `TenderIntelligenceApplicationTests` (2 tests): Spring context wiring + live `MockMvc` `/api/v1/health`.
- `HealthControllerTest` (1 test): `@WebMvcTest` + `@MockitoBean` verification of `/api/v1/health`.
- `GlobalExceptionHandlerTest` (4 tests): `404`, `405`, `400` validation, and `500` non-leakage error DTO verification.
- `FileTypeDetectorTest` (6 tests): PDF magic bytes, synthetic OOXML `.xlsx` container (`[Content_Types].xml` + `xl/workbook.xml`), plain ZIP / `.docx` rejection, OLE2 `.xls` header, truncated ZIP rejection, and non-document bytes.
- `FileValidationServiceTest` (7 tests): Valid PDF/XLSX/XLS, `application/octet-stream` compatibility, missing/empty/`413` size, blank/path-traversal filenames, unsupported extensions, extension-signature mismatch, and MIME mismatch.
- `DocumentUploadServiceTest` (2 tests): Mockito verification of upload orchestration and exception propagation.
- `DocumentUploadControllerTest` (10 tests): Full `MockMvc` coverage of `POST /api/v1/documents/upload` across valid PDF/XLSX/XLS, missing/empty/unsupported/spoofed/truncated-ZIP/path-traversal/oversized/MIME-mismatch uploads.
- `PdfDocumentParserTest` (7 tests): Digital multi-page PDF with page numbers, scanned PDF `OcrUnavailableException` when OCR unavailable, mixed PDF `PARTIAL_SUCCESS` with warning, scanned PDF with mocked `OcrService`, OCR processing error propagation, max PDF page limit, corrupted PDF, and encrypted PDF.
- `ExcelDocumentParserTest` (3 tests): Multi-sheet `.xlsx` & `.xls` extraction (strings, numbers, booleans, formatted dates, blank cells, evaluated formulas, `sheetName`/`rowNumber`/`columnNumber`/`cellReference`), plus corrupted workbook & arbitrary ZIP rejection.
- `TesseractCliOcrServiceTest` (3 tests): `isAvailable() == false` when disabled/missing executable, `OcrUnavailableException` on `recognizeText`, and image dimension/null guards.
- `DocumentParserFactoryTest` (2 tests): Format-to-parser resolution (`PDF`, `XLSX`, `XLS`) and missing/null format errors.
- `DocumentParsingControllerTest` (5 tests): End-to-end `MockMvc` `POST /api/v1/documents/parse` for digital PDF, `.xlsx`, `.xls`, corrupted/encrypted PDF (`422`), scanned PDF without Tesseract (`503`), invalid uploads (`400`/`415`), and asserting zero leftover temp files.
- **OCR Verification Note:** Tesseract OCR is not installed on this development machine; therefore, scanned-page OCR text recognition is verified via mocked `OcrService`, while unavailable-OCR handling (`503 OCR_ENGINE_UNAVAILABLE`) is verified against the real `TesseractCliOcrService`. Live Tesseract execution remains unverified until Tesseract is installed on a target host.
