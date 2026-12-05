# Release Checklist: Tender Intelligence System (TIS)

**Target Milestone:** Phase 12 — Documentation and Final Release  
**Status:** Not Started

> [!IMPORTANT]
> Every item below must be independently verified with recorded evidence before final release and GitHub submission.

---

## 1. Specification & Functional Compliance
- [ ] Official Analyzer Technologies Challenge 2 specification fully reviewed and mapped in `REQUIREMENTS.md`.
- [ ] All required input formats (text PDF, `.xlsx`/`.xls`, scanned PDF, and any extra brief-mandated formats) supported.
- [ ] All required pump technical parameters extracted and linked to individual pumps.
- [ ] All required bidding conditions extracted and categorized.
- [ ] Output JSON schema strictly matches Challenge 2 specification and passes Jakarta Validation.
- [ ] Source references preserved for extracted items where required.

## 2. Code Quality & Architecture
- [ ] Modular monolithic package structure (`com.tis.tenderintelligence.*`) maintained without circular dependencies.
- [ ] No hardcoded environment-specific paths or secrets in source control.
- [ ] Global exception handling returns consistent, non-leaking error responses.
- [ ] Temporary uploaded files are cleaned up after processing.

## 3. Testing & Verification
- [ ] Full Maven build and test suite (`mvn verify`) passes with 0 failures and 0 skipped critical tests.
- [ ] Unit tests cover parsers, normalizers, extractors, validators, and exception handlers.
- [ ] Integration and API tests cover valid, invalid, empty, corrupted, multi-pump, and missing-spec scenarios.
- [ ] All phase test evidence updated in `tests/phase-01/` through `tests/phase-11/`.

## 4. Documentation & Git Hygiene
- [ ] `README.md` includes clear setup, Tesseract prerequisites, run instructions, and API usage.
- [ ] All `docs/architecture/` and `docs/technical/` files match the final implemented code.
- [ ] `TASK_TRACKER.md` has all tasks accurately updated (`VERIFIED` only with passing evidence).
- [ ] `DEVELOPMENT_LOGBOOK.md` contains complete chronological entries up to Phase 12.
- [ ] `git status` and `git diff` reviewed; no temporary files, logs, or secrets tracked.
