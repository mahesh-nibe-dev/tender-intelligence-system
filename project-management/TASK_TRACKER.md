# Task Tracker: Tender Intelligence System (TIS)

**Last Updated:** 2026-12-06  
**Status Legend:** `NOT_STARTED` | `IN_PROGRESS` | `BLOCKED` | `COMPLETED` | `VERIFIED`

> [!NOTE]
> A task must NOT be marked `VERIFIED` unless its completion criteria and relevant tests/reviews have been executed and passed.

---

## Active & Planned Tasks

| ID | Task Description | Phase | Priority | Dependencies | Status | Completion Criteria | Testing Status |
|---|---|---|---|---|---|---|---|
| TIS-001 | Inspect repository and establish project-management, architecture, and phase testing documentation skeleton | 01 | Critical | None | `COMPLETED` | All governance, architecture placeholder, and phase testing directories/docs created and committed (`4d16b9a`) | Review Passed (Docs verified; awaiting Phase 1 sign-off) |
| TIS-002A | Complete Phase 1 baseline requirements analysis (problem analysis, FRs, NFRs, user workflows, input/output analysis, acceptance criteria, MVP scope, assumptions/open questions) | 01 | Critical | TIS-001 | `COMPLETED` | `REQUIREMENTS.md`, `USER_WORKFLOWS.md`, `INPUT_OUTPUT_SPECIFICATION.md`, and `ACCEPTANCE_CRITERIA.md` completed with confirmed vs. proposed vs. pending items separated | `NOT_RUN` (Awaiting user review of Phase 1 docs) |
| TIS-002B | Confirm requirements, exact output JSON schema, input formats, and SLAs against official Analyzer Technologies Challenge 2 specification | 01 | Critical | TIS-002A | `BLOCKED` | Official Challenge 2 spec reviewed; open questions (`OQ-01`–`OQ-09`) and `[CONFIRMATION REQUIRED]` items resolved | `NOT_RUN` (Blocked: awaiting official spec) |
| TIS-003 | Finalize modular monolithic system architecture, component design, data flow, and API contracts | 02 | Critical | TIS-002A, TIS-002B | `NOT_STARTED` | `SYSTEM_ARCHITECTURE.md`, `COMPONENT_DESIGN.md`, `DATA_FLOW.md`, and `API_DESIGN.md` updated with finalized contracts | `NOT_RUN` |
| TIS-004 | Initialize Maven, Java 21, Spring Boot 3 project, package structure, and startup verification | 03 | High | TIS-003 | `NOT_STARTED` | `pom.xml`, `src/main/java/com/tis/tenderintelligence/...`, and Spring Boot context test compile and pass | `NOT_RUN` |
| TIS-005 | Implement document upload endpoint, format/size validation, and safe temp file handling | 04 | High | TIS-004 | `NOT_STARTED` | Multipart upload API rejects invalid/oversized/empty files, prevents path traversal, and cleans temp files | `NOT_RUN` |
| TIS-006 | Implement text-based PDF parser (Apache PDFBox) with source references | 05 | High | TIS-005 | `NOT_STARTED` | Extracts text and page references from text PDFs; handles empty/corrupted PDFs cleanly | `NOT_RUN` |
| TIS-007 | Implement Excel parser (Apache POI) for `.xlsx`/`.xls` with sheet/row/cell references | 05 | High | TIS-005 | `NOT_STARTED` | Extracts tabular content with sheet/row/cell provenance; handles empty/malformed sheets | `NOT_RUN` |
| TIS-008 | Implement scanned PDF OCR processor (Tesseract OCR) with source references | 05 | High | TIS-005 | `NOT_STARTED` | Renders/OCRs scanned PDF pages preserving page refs and handling low-quality/empty scans | `NOT_RUN` |
| TIS-009 | Implement text, whitespace, and unit normalization preserving numerical integrity | 06 | High | TIS-006, TIS-007, TIS-008 | `NOT_STARTED` | Normalizes whitespace/units reliably without altering raw numbers; unit tests pass | `NOT_RUN` |
| TIS-010 | Implement pump-specific technical requirement extractor (multi-pump & missing values) | 07 | Critical | TIS-009 | `NOT_STARTED` | Associates parameters to individual pumps, handles missing values, retains source refs | `NOT_RUN` |
| TIS-011 | Implement bidding condition extractor (categorization, eligibility, mandatory docs) | 08 | Critical | TIS-009 | `NOT_STARTED` | Categorizes bidding conditions and retains source refs; unit tests pass | `NOT_RUN` |
| TIS-012 | Implement structured JSON models, Jackson serialization, and Jakarta Validation | 09 | Critical | TIS-010, TIS-011 | `NOT_STARTED` | Output JSON strictly matches Challenge 2 schema and passes validation tests | `NOT_RUN` |
| TIS-013 | Integrate end-to-end processing pipeline and global exception handling | 10 | Critical | TIS-012 | `NOT_STARTED` | Full upload-to-JSON pipeline executes end-to-end with consistent error responses | `NOT_RUN` |
| TIS-014 | Execute full QA suite (unit, integration, API, functional, negative, regression) | 11 | Critical | TIS-013 | `NOT_STARTED` | All test suites in `src/test/java` pass; phase-11 evidence documented | `NOT_RUN` |
| TIS-015 | Finalize documentation, verify `RELEASE_CHECKLIST.md`, and prepare GitHub submission | 12 | High | TIS-014 | `NOT_STARTED` | README, API/architecture docs, and release checklist verified; ready for final commit | `NOT_RUN` |
