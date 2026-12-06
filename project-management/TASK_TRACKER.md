# Task Tracker: Tender Intelligence System (TIS)

**Last Updated:** 2026-12-06  
**Status Legend:** `NOT_STARTED` | `IN_PROGRESS` | `AWAITING_USER_REVIEW` | `BLOCKED` | `COMPLETED` | `VERIFIED`

> [!NOTE]
> A task must NOT be marked `VERIFIED` unless its acceptance criteria and relevant tests/reviews have been executed and passed.

---

## Active & Planned Tasks

| ID | Task Description | Phase | Priority | Dependencies | Status | Completion Criteria | Testing Status |
|---|---|---|---|---|---|---|---|
| **TIS-001** | Repository initialization: inspect workspace and establish governance, architecture baseline, and phase testing structure | 01 | `P0` | None | `COMPLETED` | Governance, `docs/`, `tests/`, `README.md`, and `.gitignore` created and committed (`4d16b9a`) | Doc structure reviewed; awaiting Phase 1 sign-off |
| **TIS-002A** | Baseline requirements analysis: problem analysis, `P0`–`P2` FRs/NFRs, 13 workflows, provisional I/O models, acceptance criteria, open questions (`OQ-01`–`OQ-09`), risks, and ADRs | 01 | `P0` | TIS-001 | `AWAITING_USER_REVIEW` | `REQUIREMENTS.md`, `USER_WORKFLOWS.md`, `INPUT_OUTPUT_SPECIFICATION.md`, `ACCEPTANCE_CRITERIA.md`, `DECISION_LOG.md`, `RISK_REGISTER.md` finalized and cross-checked | Consistency audit completed; awaiting user sign-off |
| **TIS-002B** | Official requirement reconciliation: confirm exact output JSON schema, API contract, extra formats, and SLAs against official Analyzer Technologies Challenge 2 specification | 01 | `P0` | TIS-002A | `BLOCKED` | Official Challenge 2 spec obtained and reconciled; `OQ-01`–`OQ-09` resolved or approved | `NOT_RUN` (Blocked: official spec not in workspace) |
| **TIS-003** | Architecture design: define modular monolithic architecture, backend packages, processing/extraction/data/API/error/testing/deployment architectures | 02 | `P0` | TIS-002A (provisional); TIS-002B (contract freeze) | `AWAITING_USER_REVIEW` | `SYSTEM_ARCHITECTURE.md`, `COMPONENT_DESIGN.md`, `DATA_FLOW.md`, `API_DESIGN.md`, `ERROR_HANDLING.md`, `TECHNOLOGY_STACK.md`, and `TESTING_STRATEGY.md` completed with provisional boundaries labeled | Consistency & architecture review passed; awaiting user review & `TIS-002B` contract freeze |
| **TIS-004** | Initialize Maven, Java 21, Spring Boot 3 project, package structure, health endpoint, global exception foundation, and startup tests | 03 | `P0` | TIS-003 (provisional baseline) | `VERIFIED` | `pom.xml`, `application.yml`, `TenderIntelligenceApplication`, `/api/v1/health`, `GlobalExceptionHandler`, and 7 executable tests compile and pass | `PASSED` (`mvn clean test`: 7/7, `mvn clean package`: 7/7, live `GET /api/v1/health`: 200 OK) |
| **TIS-005** | Implement document upload endpoint, format/size validation, and safe temp file handling | 04 | `P0` | TIS-004 | `NOT_STARTED` | Multipart upload API rejects invalid/oversized/empty files, prevents path traversal, and cleans temp files | `NOT_RUN` |
| **TIS-006** | Implement text-based PDF parser (Apache PDFBox) with source references | 05 | `P0` | TIS-005 | `NOT_STARTED` | Extracts text and page references from text PDFs; handles empty/corrupted PDFs cleanly | `NOT_RUN` |
| **TIS-007** | Implement Excel parser (Apache POI) for `.xlsx`/`.xls` with sheet/row/cell references | 05 | `P0` | TIS-005 | `NOT_STARTED` | Extracts tabular content with sheet/row/cell provenance; handles empty/malformed sheets | `NOT_RUN` |
| **TIS-008** | Implement scanned PDF OCR processor (Tesseract OCR) with source references | 05 | `P0` | TIS-005 | `NOT_STARTED` | Renders/OCRs scanned PDF pages preserving page refs and handling low-quality/empty scans | `NOT_RUN` |
| **TIS-009** | Implement text, whitespace, and unit normalization preserving numerical integrity | 06 | `P0` | TIS-006, TIS-007, TIS-008 | `NOT_STARTED` | Normalizes whitespace/units reliably without altering raw numbers; unit tests pass | `NOT_RUN` |
| **TIS-010** | Implement pump-specific technical requirement extractor (multi-pump & missing values) | 07 | `P0` | TIS-009 | `NOT_STARTED` | Associates parameters to individual pumps, handles missing values, retains source refs | `NOT_RUN` |
| **TIS-011** | Implement bidding condition extractor (categorization, eligibility, mandatory docs) | 08 | `P0` | TIS-009 | `NOT_STARTED` | Categorizes bidding conditions and retains source refs; unit tests pass | `NOT_RUN` |
| **TIS-012** | Implement structured JSON models, Jackson serialization, and Jakarta Validation | 09 | `P0` | TIS-010, TIS-011, TIS-002B | `NOT_STARTED` | Output JSON strictly matches Challenge 2 schema and passes validation tests | `NOT_RUN` |
| **TIS-013** | Integrate end-to-end processing pipeline and global exception handling | 10 | `P0` | TIS-012 | `NOT_STARTED` | Full upload-to-JSON pipeline executes end-to-end with consistent error responses | `NOT_RUN` |
| **TIS-014** | Execute full QA suite (unit, integration, API, functional, negative, regression) | 11 | `P0` | TIS-013 | `NOT_STARTED` | All test suites in `src/test/java` pass; phase-11 evidence documented | `NOT_RUN` |
| **TIS-015** | Finalize documentation, verify `RELEASE_CHECKLIST.md`, and prepare GitHub submission | 12 | `P1` | TIS-014 | `NOT_STARTED` | README, API/architecture docs, and release checklist verified; ready for final commit | `NOT_RUN` |
