# Release Checklist: Tender Intelligence System (TIS)

**Phase:** Phase 12 — Final Documentation & Release (`TIS-015`)

**Date:** 2026-12-06

**Target Branch:** `main`

**Output Contract:** `provisional-1.0`

> Legend: `VERIFIED` | `NOT VERIFIED` | `BLOCKED` | `NOT APPLICABLE`

---

| # | Release Verification Item | Status | Evidence / Notes |
|---|---|---|---|
| 1 | **Java version verification** | `VERIFIED` | `pom.xml` sets `<java.version>21</java.version>` and `<maven.compiler.release>21</maven.compiler.release>`; compiled cleanly on Temurin JDK `25.0.4.1` with `-Xlint:all` (`0` warnings) |
| 2 | **Maven build verification** | `VERIFIED` | `mvn clean test` and `mvn clean package` execute cleanly offline and build `target/tender-intelligence-system-0.1.0-SNAPSHOT.jar` |
| 3 | **Unit test verification** | `VERIFIED` | Parsers, normalizers, validators, extractors, DTO validators, exception handlers, and architecture boundary checks pass via JUnit 5 & Mockito |
| 4 | **Integration test verification** | `VERIFIED` | `@SpringBootTest` + `MockMvc` end-to-end tests verify `POST /api/v1/tenders/analyze`, `/api/v1/documents/parse`, `/api/v1/documents/upload`, and `/api/v1/health` |
| 5 | **Concurrency test verification** | `VERIFIED` | `EndToEndAndConcurrencyQaTest` executes 8 concurrent threads across PDF, XLSX, and XLS uploads with isolated outputs (`AC-106`) |
| 6 | **API verification** | `VERIFIED` | `POST /api/v1/tenders/analyze` (`file` multipart field, HTTP `200`, `TenderExtractionResponse`, structured `ErrorResponseDto` error codes) verified |
| 7 | **PDF parsing verification** | `VERIFIED` | Digital multi-page PDF parsing, encrypted/corrupted `422` handling, page bounds, and PDF page provenance pass via Apache PDFBox `3.0.4` |
| 8 | **XLSX parsing verification** | `VERIFIED` | Multi-sheet `.xlsx` parsing (strings, numbers, dates, booleans, formulas, unusual sheet names, 0-sheet workbooks, large sheets) passes via Apache POI `5.4.0` |
| 9 | **XLS parsing verification** | `VERIFIED` | Legacy `.xls` OLE2 parsing (multi-sheet extraction, formulas, corrupted OLE2 `422`) passes via Apache POI `5.4.0` and `EndToEndAndConcurrencyQaTest` |
| 10 | **OCR limitation disclosure (live Tesseract host execution)** | `NOT VERIFIED` *(Disclosed)* | Tesseract CLI is not installed on the development host (`TIS-008` remains `IN_PROGRESS`). Mocked OCR, timeout cleanup, and `503 OCR_ENGINE_UNAVAILABLE` fallback are verified; explicitly disclosed in `README.md`, `docs/API.md`, `docs/ARCHITECTURE.md`, and `docs/PHASE_12_FINAL_REPORT.md` |
| 11 | **Schema limitation disclosure (official Challenge 2 specification)** | `BLOCKED` *(Disclosed)* | Official Analyzer Technologies Challenge 2 specification is absent (`TIS-002B` `BLOCKED`). System explicitly uses `provisional-1.0` contract; disclosed across `README.md`, `docs/API.md`, `docs/ARCHITECTURE.md`, and trackers |
| 12 | **Security checks** | `VERIFIED` | Path traversal (`..`, `/`, `\`), null-byte/blank filenames, spoofed MIME/signatures (text/ZIP/DOCX-as-XLSX), `ZipSecureFile` defaults, max upload bounds, and non-leaking `ErrorResponseDto` tested and verified |
| 13 | **Resource cleanup** | `VERIFIED` | Staging directories asserted empty (`0` leftover files) after normal PDF/XLSX/XLS runs, validation/corruption errors, mocked OCR timeout failures, and 8-thread concurrent uploads |
| 14 | **Documentation consistency** | `VERIFIED` | `README.md`, `docs/ARCHITECTURE.md`, `docs/API.md`, `docs/CONFIGURATION.md`, `docs/RELEASE_CHECKLIST.md`, `docs/PHASE_11_QA_REPORT.md`, `TASK_TRACKER.md`, `ACCEPTANCE_CRITERIA.md`, and `DEVELOPMENT_LOGBOOK.md` aligned |
| 15 | **Git working-tree cleanliness (diff hygiene / no untracked build/temp junk)** | `VERIFIED` | `git diff --check` exits `0`; `.gitignore` excludes `target/`; zero credentials, logs, or temp artifacts present (working tree holds uncommitted Phases 10–12 deliverables per no-commit policy) |
