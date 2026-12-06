# Release Checklist: Tender Intelligence System (TIS)

**Target Milestone:** Phase 12 — Documentation and Final Release (`TIS-015`)

**Status:** Complete with Documented Limitations (see [docs/RELEASE_CHECKLIST.md](../docs/RELEASE_CHECKLIST.md))

> [!IMPORTANT]
> Every item below has been independently checked with recorded evidence. Items gated on external host dependencies (`TIS-008`) or missing official specification (`TIS-002B`) remain explicitly marked open/blocked rather than passed.

---

## 1. Specification & Functional Compliance
- [ ] Official Analyzer Technologies Challenge 2 specification fully reviewed and mapped in `REQUIREMENTS.md` *(Blocked on `TIS-002B`)*.
- [x] Core input formats (text PDF, `.xlsx`, `.xls`) supported end-to-end; scanned PDFs supported via `OcrEngine`/`TesseractCliOcrService` *(live Tesseract binary execution unverified on host — `TIS-008`)*.
- [x] Pump technical parameters extracted and linked to individual pumps (`PumpRequirementExtractionService`).
- [x] Bidding conditions extracted and categorized (`BiddingConditionExtractionService`).
- [ ] Output JSON schema strictly matches Challenge 2 specification and passes Jakarta Validation *(Jakarta Validation & internal `provisional-1.0` contract pass; official Challenge 2 schema remains `BLOCKED` on `TIS-002B`)*.
- [x] Source references (`SourceLocation`: page / sheet / row / cell) preserved for all extracted items.

## 2. Code Quality & Architecture
- [x] Modular monolithic package structure (`com.tis.tenderintelligence.*`) verified free of circular dependencies (`ArchitectureBoundariesTest` — `AC-018`).
- [x] No hardcoded environment-specific paths or secrets in source control.
- [x] Global exception handling (`GlobalExceptionHandler`) returns consistent, non-leaking `ErrorResponseDto` responses.
- [x] Temporary uploaded and OCR PNG files are cleaned up deterministically in `finally` blocks.

## 3. Testing & Verification
- [x] Full Maven test & package build (`mvn clean test`, `mvn clean package`) passes with 0 failures, 0 errors, and 0 skipped tests (`117/117`).
- [x] Unit tests cover parsers, normalizers, extractors, validators, architecture boundaries, and exception handlers.
- [x] Integration, API, and 8-thread concurrency tests cover valid, invalid, empty, corrupted, multi-pump, multi-lot, and missing-spec scenarios.
- [x] Phase test/QA evidence documented (`tests/phase-01`..`tests/phase-10`, `docs/PHASE_11_QA_REPORT.md`, `docs/PHASE_12_FINAL_REPORT.md`).

## 4. Documentation & Git Hygiene
- [x] `README.md` includes setup, optional Tesseract prerequisites, run instructions, configuration overview, limitations, and API usage.
- [x] `docs/ARCHITECTURE.md`, `docs/API.md`, `docs/CONFIGURATION.md`, and `docs/RELEASE_CHECKLIST.md` match the final implemented code.
- [x] `TASK_TRACKER.md` and `ACCEPTANCE_CRITERIA.md` updated strictly with observed evidence (`TIS-008` `IN_PROGRESS`, `TIS-002B` `BLOCKED`, `TIS-015` `VERIFIED`).
- [x] `DEVELOPMENT_LOGBOOK.md` contains chronological entries through Phase 12.
- [x] `git status`, `git diff`, and `git diff --check` reviewed; no temporary files, logs, or secrets tracked.
