# Acceptance Criteria: Tender Intelligence System (TIS)

**Document Status:** Complete with Documented Assumptions — Schema & Spec Confirmation Pending  
**Last Updated:** 2026-12-06  
**Linked Specification:** [REQUIREMENTS.md](REQUIREMENTS.md)

> [!NOTE]
> Current baseline reflects Phase 12 final release verification (`provisional-1.0` contract). `AC-201`–`AC-206` remain `AWAITING_SPEC_CONFIRMATION` pending the official Challenge 2 specification (`TIS-002B`), and live host Tesseract execution (`AC-010` / `TIS-008`) remains `NOT_RUN`.

---

## 1. MVP Acceptance Criteria (`P0` Baseline)

| ID | Requirement Ref | Expected Behavior | Verification Method | Priority | Status |
|---|---|---|---|---|---|
| **AC-001** | `FR-01`, `NFR-06` | Missing multipart file part in upload request returns HTTP `400 Bad Request` with standardized JSON error payload. | MockMvc API negative test (`DocumentUploadControllerTest`) | `P0` | `PASSED` (Phase 4) |
| **AC-002** | `FR-02`, `NFR-02` | Uploaded stream is written only inside the configured isolated temp directory using a generated UUID filename; temp directory has 0 leftover files after both success and error responses. | Integration test asserting directory state post-request (`DocumentParsingControllerTest` + live `curl`) | `P0` | `PASSED` (Phase 5) |
| **AC-003** | `FR-03`, `NFR-05` | Uploading a file with spoofed extension (e.g., plain text or plain ZIP renamed to `.pdf` or `.xlsx`) fails magic-byte/container inspection and returns `400` (`INVALID_FILE_SIGNATURE`) without invoking parsers. | Unit & MockMvc negative test (`FileTypeDetectorTest`, `DocumentUploadControllerTest`) | `P0` | `PASSED` (Phase 4) |
| **AC-004** | `FR-04` | Native text PDF routes to PDFBox text extraction without OCR; image-only PDF routes to `OcrService`; mixed PDF invokes OCR only on pages lacking extractable text. | Unit test with Mockito verifying parser routing (`PdfDocumentParserTest`) | `P0` | `PASSED` (Phase 5 — mocked `OcrService`) |
| **AC-005** | `FR-05`, `NFR-06` | Uploading a `0`-byte file returns `400 Bad Request` (`EMPTY_FILE`); uploading an unsupported format returns `415` (`UNSUPPORTED_FILE_TYPE`); exceeding configured max size returns `413` (`FILE_TOO_LARGE`). | MockMvc boundary test (`DocumentUploadControllerTest`) | `P0` | `PASSED` (Phase 4 — provisional 10MB limit) |
| **AC-006** | `FR-06`, `NFR-05` | Filenames containing path traversal patterns (`../../file.pdf`, `C:\...`) or blank names are rejected with `400` (`INVALID_FILENAME`) and never touch filesystem paths or leak in responses. | Security unit & MockMvc test (`FileValidationServiceTest`, `DocumentUploadControllerTest`) | `P0` | `PASSED` (Phase 4) |
| **AC-007** | `FR-06`, `NFR-02` | Corrupted/truncated PDF or Excel containers and encrypted files fail cleanly with `422` (`CORRUPTED_DOCUMENT` / `ENCRYPTED_DOCUMENT`) structured error JSON and zero unhandled exceptions. | Negative parser unit & MockMvc tests (`PdfDocumentParserTest`, `ExcelDocumentParserTest`, `DocumentParsingControllerTest`) | `P0` | `PASSED` (Phase 5) |
| **AC-008** | `FR-07` | Multi-page text PDF extracts ordered text segments for pages `1..N`, each preserving exact page number provenance. | PDFBox unit & MockMvc tests (`PdfDocumentParserTest`, `DocumentParsingControllerTest`) | `P0` | `PASSED` (Phase 5) |
| **AC-009** | `FR-09` | Multi-sheet `.xlsx` and `.xls` workbooks extract visible sheets, rows, and cells (including evaluated formula values) with `sheetName`, `rowNumber`, `columnNumber`, and `cellReference` provenance; blank cells skipped cleanly. | POI unit & MockMvc tests (`ExcelDocumentParserTest`, `DocumentParsingControllerTest`) | `P0` | `PASSED` (Phase 5) |
| **AC-010** | `FR-11`, `NFR-02` | Scanned PDF pages render via PDFBox and invoke `OcrService` with page numbers; unavailable Tesseract binary/`tessdata` returns `503` (`OCR_ENGINE_UNAVAILABLE`) or `PARTIAL_SUCCESS` warning on mixed PDFs. | `PdfDocumentParserTest` (mocked OCR) & `TesseractCliOcrServiceTest` / `DocumentParsingControllerTest` (unavailable OCR); live host OCR `NOT_RUN` | `P0` | `PARTIAL` (Mocked & Unavailable `PASSED`; Live Host OCR `NOT_RUN`) |
| **AC-011** | `FR-14`, `FR-15`, `NFR-08` | Whitespace/line-break & NFC normalization cleans formatting while preserving exact digits, decimals, leading zeros, negative signs, ranges (`15-85`, `15–85`), ratios (`100/120`), and original text/units (`m³/h`, `GPM`, `bar`, `°C`). | Normalizer & service unit tests (`WhitespaceNormalizerTest`, `UnitNormalizerTest`, `TextNormalizationServiceTest`) | `P0` | `PASSED` (Phase 6) |
| **AC-012** | `FR-18` | A tender containing 2+ distinct pumps produces separate structured pump entries without cross-contaminating parameters between pumps. | Multi-pump extractor unit test (`PumpRequirementExtractionServiceTest`) | `P0` | `PASSED` (Phase 7) |
| **AC-013** | `FR-19`, `NFR-08` | Absent or unstated pump parameters remain explicitly missing (`missingCoreFields`) and are never defaulted to `0` or fabricated values. | Sparse-tender extractor unit test (`PumpRequirementExtractionServiceTest`) | `P0` | `PASSED` (Phase 7) |
| **AC-014** | `FR-21`, `NFR-08` | Every extracted pump requirement and bidding condition carries traceable source provenance (document name, page number, or sheet/row/cell). | `PumpRequirementExtractionServiceTest` (Phase 7) & `BiddingConditionExtractionServiceTest` (Phase 8) | `P0` | `PASSED` (Phase 7 & Phase 8) |
| **AC-015** | `FR-23` | Output DTOs pass Jakarta Validation checks prior to serialization; invalid internal output states are caught and mapped to controlled `500` error JSON. | Validator & output serialization tests (`TenderExtractionResponseValidationTest`) & controller error mapping (`TenderAnalysisControllerTest`) | `P0` | `PASSED` (Phase 9 & Phase 10) |
| **AC-016** | `FR-26` | A valid, readable document containing zero pump specifications or bidding conditions returns `200 OK` with empty structured collections rather than an error. | End-to-end MockMvc test with irrelevant valid PDF (`TenderAnalysisIntegrationTest`) | `P0` | `PASSED` (Phase 10) |
| **AC-017** | `FR-27`, `NFR-05`, `NFR-07` | All `4xx`/`5xx` responses emit consistent structured error JSON containing HTTP status, error code, safe message, and timestamp, with zero stack traces or raw tender text dumps. | `@RestControllerAdvice` & MockMvc tests (`GlobalExceptionHandlerTest`, `DocumentUploadControllerTest`) | `P0` | `PASSED` (Phase 3–4) |
| **AC-018** | `NFR-03`, `NFR-09` | Modular package boundaries (`com.tis.tenderintelligence.*`) have no circular dependencies, externalize environment config, and `mvn verify` passes offline. | `ArchitectureBoundariesTest`, `OcrEngine` boundary refactor & offline Maven package build (Phase 12) | `P0` | `PASSED` (Phase 12 — acyclic sub-package graph verified; `parser` has zero dependency on `service`) |

---

## 2. Important Enhancements (`P1` / `P2` Proposed Criteria)

| ID | Requirement Ref | Expected Behavior | Verification Method | Priority | Status |
|---|---|---|---|---|---|
| **AC-101** | `FR-08` | Tabular/multi-column PDF datasheets keep row parameter labels aligned with their corresponding values during extraction. | PDF layout unit test | `P1` | `NOT_IMPLEMENTED` |
| **AC-102** | `FR-10` | Merged header/category cells in Excel pump schedules propagate context across spanned rows. | POI merged-cell unit test | `P1` | `NOT_IMPLEMENTED` |
| **AC-103** | `FR-16` | Logical section segmentation separates candidate technical specs from commercial/bidding clauses without dropping unclassified text. | Sectionizer unit test | `P1` | `NOT_IMPLEMENTED` |
| **AC-104** | `FR-24` | Partial extraction issues (e.g., unreadable scan page, conflicting parameter values, ambiguous unit/association) emit non-fatal warnings while preserving valid extracted items. | Partial/conflicting fixture unit tests (`PdfDocumentParserTest`, `PumpRequirementExtractionServiceTest`, `BiddingConditionExtractionServiceTest`) | `P1` | `PASSED` (Phase 5, 7 & 8) |
| **AC-105** | `FR-28` | Service health endpoint returns `200 OK`; response metadata reports processing outcome (`SUCCESS` / `PARTIAL_SUCCESS` / `FAILED`) if schema permits. | MockMvc health (`HealthControllerTest`) & E2E response metadata (`TenderAnalysisIntegrationTest`) | `P1` | `PASSED` (Phase 3 & Phase 10) |
| **AC-106** | `NFR-04` | Concurrent document uploads execute independently without cross-request data leakage or temp-file collisions. | Concurrent integration test (`EndToEndAndConcurrencyQaTest`, Phase 11) | `P1` | `PASSED` (Phase 11 — 8 concurrent threads) |
| **AC-107** | `FR-13` | Optional grayscale/contrast preprocessing preserves or improves OCR digit accuracy on low-contrast scanned fixtures. | Controlled OCR fixture comparison | `P2` | `NOT_IMPLEMENTED` |
| **AC-108** | `FR-22` | Critical submission deadlines and mandatory certifications are flagged in metadata without altering extracted clause wording. | Bid extractor unit test | `P2` | `NOT_IMPLEMENTED` |

---

## 3. Criteria Awaiting Official Specification Confirmation

| ID | Requirement Ref | Expected Behavior (Pending Official Confirmation) | Open Question Ref | Priority | Status |
|---|---|---|---|---|---|
| **AC-201** | `FR-01`, `NFR-06` | Valid tender upload uses the officially specified HTTP method, endpoint URI, multipart parameter name(s), and single/multi-file contract, returning HTTP `200 OK` JSON. | `OQ-04`, `OQ-05` | `P0` | `AWAITING_SPEC_CONFIRMATION` |
| **AC-202** | `FR-05`, `NFR-01` | Uploads exceeding the officially confirmed maximum file size or page-count threshold return `413 Payload Too Large` and complete within target latency bounds. | `OQ-07` | `P0` | `AWAITING_SPEC_CONFIRMATION` |
| **AC-203** | `FR-12` | Any additional input formats mandated by Challenge 2 (e.g., standalone images, `.docx`, `.csv`) are supported by dedicated parsers or explicitly excluded if not required. | `OQ-03` | `P1` | `AWAITING_SPEC_CONFIRMATION` |
| **AC-204** | `FR-17`, `FR-20` | Extracted pump parameter fields and bidding condition categories match the canonical taxonomy and accuracy criteria defined in Challenge 2. | `OQ-02`, `OQ-06` | `P0` | `AWAITING_SPEC_CONFIRMATION` |
| **AC-205** | `FR-25` | Serialized output JSON passes 100% schema validation (field names, nesting, types, unit representation, missing-value convention, provenance format) against the official Challenge 2 JSON schema. | `OQ-02`, `OQ-08` | `P0` | `AWAITING_SPEC_CONFIRMATION` |
| **AC-206** | `FR-27`, `NFR-07` | Error JSON format and encrypted/multilingual document behavior match any official Challenge 2 error-contract or scope rules. | `OQ-05`, `OQ-09` | `P0` | `AWAITING_SPEC_CONFIRMATION` |
