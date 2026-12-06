# Phase 11 QA Report: Tender Intelligence System (TIS)

**Task ID:** `TIS-014`  
**Phase:** Phase 11 — Testing & Quality Assurance  
**Date:** 2026-12-06  
**Output Contract Audited:** `provisional-1.0` (`POST /api/v1/tenders/analyze`, multipart field `file`)

---

## 1. Executive Summary

Phase 11 executed full-stack quality assurance across all implemented layers of the Tender Intelligence System (Phases 3–10): upload/security validation, PDF/XLS/XLSX parsing, OCR unavailability/timeout error handling, text/unit normalization, pump technical requirement extraction, bidding condition extraction, structured JSON generation/validation, end-to-end HTTP orchestration, and concurrent upload isolation.

During QA execution, **two genuine defects** were reproduced via failing tests, analyzed to root cause, fixed surgically in production code, and verified by permanent regression tests:
1. **Commercial/experience bidding clauses leaking into pump technical specifications** (`PumpParameterExtractor`).
2. **Multi-lot multi-valued bidding conditions collapsing distinct lot scopes during deduplication** (`BiddingConditionExtractionService`).

All **116 automated tests** across **27 test classes** compile cleanly with `-Xlint:all` (0 compiler warnings) and pass with **0 failures, 0 errors, and 0 skipped tests**. Offline packaging (`mvn clean package`) produces `target/tender-intelligence-system-0.1.0-SNAPSHOT.jar`.

---

## 2. QA Scope

Audit and test coverage spanned Areas A–H and Security/Concurrency:
- **Area A — Upload & Input Validation:** zero-byte files, oversized files, missing multipart `file` part, wrong HTTP method, unsupported extensions, spoofed signatures (plain text / generic ZIP / DOCX renamed to `.xlsx`), truncated OOXML/OLE2 headers, MIME mismatches, traversal filenames (`..\`, null bytes), Unicode filenames, and uppercase extensions (`.PDF`, `.XLSX`).
- **Area B — Document Parsing (PDF, XLSX, XLS):** digital multi-page PDFs, blank/0-sheet workbooks, sparse blank rows/missing cells, numeric/string/boolean/date/evaluated-formula/error-formula cells, unusual sheet names (`Pump & Bid (v1)!`), large worksheets (400 rows / 800 cells), encrypted PDFs, and corrupted PDF/XLSX/XLS containers.
- **Area C — OCR Failure & Fallback Handling:** scanned-only PDF returning HTTP `503 OCR_ENGINE_UNAVAILABLE`, mixed PDF returning `PARTIAL_SUCCESS` with warning, missing/disabled Tesseract CLI binary verification, and mocked OCR timeout (`OcrProcessingException`) propagation with temporary file cleanup.
- **Area D — Text & Unit Normalization:** NFC normalization, invisible/control whitespace cleanup, preservation of trailing decimals (`150.00`, `007.50`), negative numbers (`-15.5 °C`), ranges (`15-85`), ratios (`100/120`), Indian commas (`5,00,000`), subscripts/superscripts (`CO₂`, `H₂O`, `m³`), and idempotency.
- **Area E — Pump Requirement Extraction:** single/multi-pump separation, `"Flow rate: TBD"`, cross-page conflicting parameters, missing core fields never defaulted, source provenance preservation, and commercial/experience leakage prevention.
- **Area F — Bidding Condition Extraction:** all categories, EMD vs. performance bank guarantee separation, bid validity vs. tender validity, payment milestones vs. delivery periods, previous experience vs. installation obligations, multi-lot single-valued and multi-valued scope preservation, `UNCLASSIFIED`/`AMBIGUOUS` retention, and Excel cell provenance.
- **Area G — Structured JSON Generation & Validation:** `provisional-1.0` schema structure, Jackson serialization, summary metric accuracy, metadata mismatch detection, and Jakarta Bean Validation enforcement.
- **Area H — End-to-End API, Security & Concurrency (`AC-106` / `NFR-04`):** `POST /api/v1/tenders/analyze` with PDF, XLSX, and XLS documents, zero stack-trace/internal-path leakage in error JSON, isolated UUID temp-file cleanup on success/failure, and 8-thread concurrent upload execution.

---

## 3. Test Suites Executed

| Suite / Layer | Test Classes | Focus |
|---|---|---|
| Startup & Config | `TenderIntelligenceApplicationTests`, `HealthControllerTest`, `GlobalExceptionHandlerTest` | Spring context, `/api/v1/health`, `400`/`404`/`405`/`500` non-leakage |
| Upload & Validation | `FileTypeDetectorTest`, `FileValidationServiceTest`, `DocumentUploadServiceTest`, `DocumentUploadControllerTest` | Magic bytes, ZIP/OLE2 checks, MIME, size, traversal |
| Parsing & OCR | `PdfDocumentParserTest`, `ExcelDocumentParserTest`, `DocumentParserFactoryTest`, `TesseractCliOcrServiceTest`, `DocumentParsingControllerTest` | PDFBox, POI `.xlsx`/`.xls`, `503` unavailable OCR, corrupt/encrypted `422` |
| Normalization | `WhitespaceNormalizerTest`, `UnitNormalizerTest`, `TextNormalizationServiceTest` | Whitespace/NFC, conservative unit normalization, precision preservation |
| Extraction (Phases 7–8) | `PumpIdentifierExtractorTest`, `PumpParameterExtractorTest`, `PumpRequirementExtractionServiceTest`, `BiddingConditionExtractorTest`, `BiddingConditionExtractionServiceTest` | Multi-pump, multi-lot, conflicts, ambiguity, provenance |
| JSON & E2E (Phases 9–10) | `TenderExtractionResponseValidationTest`, `StructuredJsonGenerationServiceTest`, `TenderAnalysisServiceTest`, `TenderAnalysisControllerTest`, `TenderAnalysisIntegrationTest` | DTO validation, `provisional-1.0` JSON, E2E PDF/XLSX/XLS & negative flows |
| Phase 11 QA Additions | `PipelineEdgeCaseQaTest`, `EndToEndAndConcurrencyQaTest` | Edge cases, defect regressions, OCR timeout cleanup, 8-thread concurrency |

---

## 4. Scenario Coverage Matrix

| Scenario | Layer(s) Tested | Result |
|---|---|---|
| Digital PDF end-to-end (`POST /api/v1/tenders/analyze`) | Unit, Service, Integration | `PASS` |
| Multi-sheet `.xlsx` & `.xls` end-to-end | Unit, Integration | `PASS` |
| Uppercase extension (`.PDF`) & Unicode filename (`UPPER-UNICODE-αβγ.PDF`, `pompe-αβγ.xlsx`) | Validation, E2E | `PASS` |
| DOCX renamed to `.xlsx`, corrupted `.xlsx`, corrupted `.xls` | Validation, Parser, E2E | `PASS` (`400` / `422`) |
| Path traversal (`..\..\evil.pdf`) & null byte (`evil\0.pdf`) | Validation | `PASS` (`400`) |
| Scanned-only PDF without Tesseract (`tis.ocr.enabled=false`) | Parser, E2E | `PASS` (`503 OCR_ENGINE_UNAVAILABLE`) |
| Mocked OCR timeout (`OcrProcessingException`) & staged temp cleanup | Parser + `DocumentParsingService` | `PASS` |
| Zero-sheet workbook, blank rows, error formula, unusual sheet name, 800-cell sheet | `ExcelDocumentParser` | `PASS` |
| Subscripts (`CO₂`, `H₂O`), negatives (`-15.5 °C`), `007.50`, `5,00,000`, `15-85` | Normalizers | `PASS` |
| Bidding clause exclusion from pump specs (`Previous supply experience`, `Warranty`, `PBG`) | `PumpParameterExtractor`, E2E | `PASS` (after fix #1) |
| Multi-lot multi-valued bidding condition separation (`Lot 1` vs `Lot 2` `INSPECTION_TESTING`) | `BiddingConditionExtractionService` | `PASS` (after fix #2) |
| Concurrent 8-thread PDF/XLSX/XLS uploads (`ExecutorService` + `CountDownLatch`) | `EndToEndAndConcurrencyQaTest` | `PASS` (zero leakage / zero leftover temp files) |

---

## 5. Defects Discovered and Fixed

### Defect QA-01: Experience / Commercial Clauses Leaking into Pump Technical Requirements (`Medium`)
- **Reproduced By:**
  - `PipelineEdgeCaseQaTest.pumpExtractionDoesNotLeakCommercialClausesIntoPumpParameters`
  - `EndToEndAndConcurrencyQaTest.analyzeHandlesComplexMultiPumpPdfWithConflictsUnclassifiedConditionsAndNoStackTraceLeaks`
- **Observed Behavior:** Inside a pump section (`P-101`), `"Previous supply experience: 5 years mandatory"` was extracted under `pumpRequirements[0].additionalRequirements` as `ADDITIONAL_TECHNICAL_SPEC` (`parameterName: "Previous supply experience"`).
- **Expected Behavior:** Experience, commercial, and statutory bidding clauses must never enter pump technical parameters.
- **Fix Applied:** Updated [PumpParameterExtractor.java](file:///C:/Users/Mahesh/Desktop/Tender%20Intelligence%20System/src/main/java/com/tis/tenderintelligence/extractor/PumpParameterExtractor.java):
  1. Expanded `BIDDING_EXCLUSION` to reject commercial, contractual, statutory, and experience clauses (`previous supply`, `supply experience`, `similar work`, `customer reference`, `performance [bank] guarantee`, `performance security`, `pbg`, `warranty`, `defect liability`, `retention money`, `delivery period/schedule/time`, `payment terms`, `advance payment`, `gst registration`, `pan registration`, `oem authorization`, `third-party inspection`, `pre-bid`, `tender validity`, `bid opening`, `net worth`).
  2. Tightened `isLikelyTechnicalKey` so `"supply"` only matches explicit technical supply keys (`"supply"`, `"power supply"`, `"electrical supply"`, `"water supply"`, `"fluid supply"`).

### Defect QA-02: Multi-Lot Multi-Valued Bidding Conditions Collapsing Distinct Lots (`Medium`)
- **Reproduced By:**
  - `PipelineEdgeCaseQaTest.multiLotMultiValuedBiddingConditionsKeepDistinctLotScopesWithoutFalseDeduplication`
- **Observed Behavior:** `"Lot 1: Third-party inspection required prior to dispatch."` (Page 1) and `"Lot 2: Third-party inspection required prior to dispatch."` (Page 2), both extracted as `BiddingConditionType.INSPECTION_TESTING` (`singleValued == false`) with `context == null`, were collapsed into a single condition (dropping Lot 2).
- **Expected Behavior:** Distinct lot/package/schedule qualifiers must prevent false deduplication across both single-valued and multi-valued bidding condition types.
- **Fix Applied:** Updated [BiddingConditionExtractionService.java](file:///C:/Users/Mahesh/Desktop/Tender%20Intelligence%20System/src/main/java/com/tis/tenderintelligence/service/BiddingConditionExtractionService.java):
  1. Extracted `effectiveScopeToken(BiddingCondition)` checking `context()` first and falling back to `originalText()`.
  2. Included `scopeToken` in `bucketKeyFor(...)` for multi-valued conditions whenever present.
  3. Updated `hasDistinctScopeQualifier(...)` to compare `effectiveScopeToken(first)` vs `effectiveScopeToken(second)`.

---

## 6. Root Cause Analysis

1. **QA-01 Root Cause:** `PumpParameterExtractor.isLikelyTechnicalKey` used a broad `lower.contains("supply")` check designed for `"power supply"` / `"electrical supply"` while `BIDDING_EXCLUSION` omitted experience/commercial labels such as `"previous supply"` and `"warranty"`.
2. **QA-02 Root Cause:** `BiddingConditionExtractionService.bucketKeyFor` appended scope qualifiers only when `type.singleValued()` was true, and `isEquivalentCondition` checked scope tokens exclusively in `context()` rather than falling back to `originalText()`. Consequently, multi-valued conditions carrying inline lot prefixes (`Lot 1:`, `Lot 2:`) with the same extracted description collided in the same map bucket and matched as duplicates.

---

## 7. Regression Test Additions

- [PipelineEdgeCaseQaTest.java](file:///C:/Users/Mahesh/Desktop/Tender%20Intelligence%20System/src/test/java/com/tis/tenderintelligence/qa/PipelineEdgeCaseQaTest.java) (7 tests):
  - `validationAcceptsUppercaseAndUnicodeFilenamesAndRejectsDocxSpoofAndTraversal`
  - `excelParserHandlesZeroSheetWorkbookSparseBlankRowsUnusualSheetNamesAndLargeSheet`
  - `ocrTimeoutDuringParsingPropagatesCleanlyAndDeletesStagedTempFile`
  - `normalizationPreservesSubscriptsSuperscriptsNegativesLeadingZerosIndianCommasAndIsIdempotent`
  - `pumpExtractionDoesNotLeakCommercialClausesIntoPumpParameters`
  - `multiLotMultiValuedBiddingConditionsKeepDistinctLotScopesWithoutFalseDeduplication`
  - `corruptedWorkbookThrowsCorruptedDocumentException`
- [EndToEndAndConcurrencyQaTest.java](file:///C:/Users/Mahesh/Desktop/Tender%20Intelligence%20System/src/test/java/com/tis/tenderintelligence/qa/EndToEndAndConcurrencyQaTest.java) (3 tests):
  - `analyzeHandlesComplexMultiPumpPdfWithConflictsUnclassifiedConditionsAndNoStackTraceLeaks`
  - `analyzeMapsScannedPdfDocxSpoofCorruptedExcelMissingPartAndWrongMethodCorrectly`
  - `concurrentDocumentUploadsExecuteIndependentlyWithoutDataLeakageOrTempFileLeaks`

---

## 8. End-to-End Pipeline Verification Summary

`POST /api/v1/tenders/analyze` was executed end-to-end through MockMvc against real Spring beans (`TenderAnalysisController` → `TenderAnalysisService` → `DocumentParsingService` → `TextNormalizationService` → `PumpRequirementExtractionService` → `BiddingConditionExtractionService` → `StructuredJsonGenerationService`) with digital PDF, `.xlsx`, `.xls`, scanned PDF, spoofed DOCX, corrupted `.xls`/`.pdf`, empty file, missing file part, and wrong HTTP method inputs. Every error response mapped cleanly through `GlobalExceptionHandler` with structured JSON and zero internal exception leakage.

---

## 9. Security & Resource Cleanup Verification

- Path traversal (`..\..\evil.pdf`) and null-byte filenames (`evil\0.pdf`) rejected with HTTP `400 INVALID_FILENAME` before any temp-file staging.
- DOCX ZIP masquerading as `.xlsx` rejected with `400 INVALID_FILE_SIGNATURE` via `[Content_Types].xml` + `xl/workbook.xml` verification.
- Truncated/corrupted XLS containing OLE2 header rejected cleanly with `422 CORRUPTED_DOCUMENT`.
- Scanned PDF with OCR disabled/unavailable rejected cleanly with `503 OCR_ENGINE_UNAVAILABLE`.
- Isolated temporary staging directories asserted empty (`Files.list(...).count() == 0`) after:
  - Normal PDF, `.xlsx`, and `.xls` analyses
  - Validation and corruption failures
  - Mocked OCR timeout failure (`OcrProcessingException`)
  - 8 simultaneous multi-threaded `POST /api/v1/tenders/analyze` executions

---

## 10. Acceptance Criteria Review

- **`AC-001`–`AC-009`, `AC-011`–`AC-017`, `AC-104`:** Remain `PASSED` and re-verified in full QA run.
- **`AC-010` (`FR-11`, `NFR-02`):** Remains `PARTIAL` — mocked OCR and unavailable-OCR `503` error handling pass, including timeout cleanup; live Tesseract binary execution remains `NOT_RUN` on this host.
- **`AC-018` (`NFR-03`, `NFR-09`):** Offline build/package passes; however, package-import inspection showed `PdfDocumentParser` (`com.tis.tenderintelligence.parser`) imports `com.tis.tenderintelligence.service.OcrService` while `DocumentParsingService` (`com.tis.tenderintelligence.service`) imports `com.tis.tenderintelligence.parser.*`. Spring runtime wiring has no circular bean dependencies, so `AC-018` is recorded as `PARTIAL` pending optional Phase 12/maintenance interface move if strict package acyclicity is desired.
- **`AC-106` (`NFR-04`):** Promoted to `PASSED` (Phase 11) via 8-thread concurrent MockMvc test (`EndToEndAndConcurrencyQaTest.concurrentDocumentUploadsExecuteIndependentlyWithoutDataLeakageOrTempFileLeaks`).
- **`AC-201`–`AC-206`:** Remain `AWAITING_SPEC_CONFIRMATION` (official Challenge 2 specification missing, `TIS-002B` `BLOCKED`).

---

## 11. Open Limitations & Risks

1. **Live Tesseract CLI Execution Unverified (`TIS-008` `IN_PROGRESS`):** `tesseract` binary is not installed on the current Windows host. All OCR execution tests used either unavailable-binary `503` paths or mocked `OcrService`.
2. **Official Challenge 2 Schema Absent (`TIS-002B` `BLOCKED`):** JSON contract remains `provisional-1.0`. Exact field names, taxonomy, and SLA limits must be reconciled once the official specification is supplied.
3. **Package-Level Mutual Import (`parser` <-> `service`):** `PdfDocumentParser` depends on `service.OcrService` while `DocumentParsingService` depends on `parser.DocumentParserFactory` / `DocumentParser`. Beans remain acyclic, but moving `OcrService` into a `parser` or dedicated `ocr` package would eliminate the package-level mutual import.

---

## 12. Documentation & Tracker Updates

- Created `docs/PHASE_11_QA_REPORT.md`
- Updated `project-management/TASK_TRACKER.md` (`TIS-014` → `VERIFIED`; `TIS-015` remains `NOT_STARTED`; `TIS-008` remains `IN_PROGRESS`; `TIS-002B` remains `BLOCKED`)
- Updated `project-management/ACCEPTANCE_CRITERIA.md` (`AC-106` → `PASSED`, `AC-018` → `PARTIAL`)
- Updated `project-management/DEVELOPMENT_LOGBOOK.md` with the Phase 11 QA entry

---

## 13. Release Readiness Recommendation

The backend application is **functionally reliable under the `provisional-1.0` contract** (`116/116` tests passing, clean JAR build, verified security validation, zero temp-file leaks, verified concurrent isolation). **Phase 11 (`TIS-014`) is complete.**

Before final release sign-off, **Phase 12 (`TIS-015` — Documentation and Release Readiness)** remains to be executed, `TIS-008` requires verification on an environment with Tesseract installed, and `TIS-002B` remains blocked pending the official Challenge 2 specification.
