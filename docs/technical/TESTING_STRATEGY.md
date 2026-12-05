# Testing Strategy: Tender Intelligence System (TIS)

**Last Updated:** 2026-12-06

---

## 1. Core Principles

1. **Continuous Testing:** Every phase has an explicit test plan and verification criteria before moving forward.
2. **Executable Tests Location:** All executable Java tests live exclusively under `src/test/java/` following standard Maven conventions.
3. **Phase Evidence Location:** Phase-specific test plans, scenario checklists, and actual execution summaries live under `tests/phase-XX/`. No duplicate or non-executable Java classes are placed in `tests/`.
4. **No Fabricated Results:** Test execution outputs must reflect real runs (`mvn test`, `mvn verify`, Postman collections). Never mark a task `VERIFIED` without passing evidence.

---

## 2. Test Levels

| Level | Scope | Tools | Target Phase(s) |
|---|---|---|---|
| **Documentation / Design Review** | Requirements completeness, architecture & API consistency | Manual checklist & traceability matrix | Phases 01–02 |
| **Unit Tests** | Individual parsers, normalizers, extractors, validators, utilities | JUnit 5, Mockito | Phases 03–09 |
| **Integration Tests** | Spring context loading, controller-to-service-to-parser wiring, file lifecycle | Spring Boot Test, MockMvc | Phases 03, 04, 10 |
| **API & Functional Tests** | End-to-end HTTP multipart upload to JSON output verification | MockMvc / RestTemplate / Postman | Phases 10–11 |
| **Negative & Security Tests** | Empty files, corrupted documents, invalid extensions, oversized payloads, path traversal | JUnit 5, MockMvc | Phases 04, 05, 11 |
| **Regression Tests** | Full test suite run after defect fixes or refactoring | `mvn verify` | Phases 05–12 |

---

## 3. Mandatory Scenario Coverage

Every applicable phase and the final QA suite (Phase 11) must cover:
- Valid input (text PDF, `.xlsx`, `.xls`, scanned PDF)
- Invalid input (unsupported formats, malformed requests)
- Missing input (no file part, missing fields)
- Empty documents (0-byte files, blank PDFs, empty Excel sheets)
- Corrupted documents (truncated/invalid binary headers)
- Unexpected formatting (irregular tables, merged cells, inconsistent units)
- Multiple pumps in a single tender
- Missing technical specifications or missing bidding conditions
- Extraction accuracy against approved fixtures
- JSON schema & structural validity

---

## 4. Phase Verification Gate

Before concluding any implementation phase:
1. Execute relevant tests via Maven (`mvn test` / `mvn verify`).
2. Record exact commands and actual pass/fail counts in `tests/phase-XX/` and `project-management/DEVELOPMENT_LOGBOOK.md`.
3. Update `project-management/TASK_TRACKER.md` (`COMPLETED` vs. `VERIFIED`).
