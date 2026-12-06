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
