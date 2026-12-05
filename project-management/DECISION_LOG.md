# Decision Log: Tender Intelligence System (TIS)

This log records significant architectural, technical, and governance decisions.

---

## ADR-001: Modular Monolithic Architecture over Distributed Microservices
- **Date:** 2026-12-06
- **Status:** Accepted
- **Context:** TIS needs to ingest documents, parse PDF/Excel/scanned PDFs, extract pump specifications and bidding conditions, and return structured JSON.
- **Decision:** Build the backend as a single modular monolithic Spring Boot 3 application using strict package boundaries (`controller`, `service`, `parser`, `extractor`, `model`, `dto`, `validation`, `exception`, `config`, `util`). Avoid Kafka, Redis, microservices, and Kubernetes.
- **Consequences:** Simpler deployment, deterministic in-process error handling, lower operational complexity, faster testing, and clean separation of concerns without network overhead.

## ADR-002: Defer Spring Boot (`pom.xml` & `src/`) Creation Until Phase 03
- **Date:** 2026-12-06
- **Status:** Accepted
- **Context:** The project roadmap separates Phase 01 (Requirement Analysis) and Phase 02 (System Architecture) from Phase 03 (Project Initialization). Furthermore, the official Challenge 2 specification is not yet in the repository.
- **Decision:** Establish project management, architecture documentation, and testing directories first, and defer creating `pom.xml` and `src/` until Phase 03 is authorized after Phase 01/02.
- **Consequences:** Prevents premature assumptions in dependencies, API models, and package implementations; keeps the repository strictly aligned with verified requirements.

## ADR-003: Strict Non-Invention Policy Pending Official Challenge 2 Specification
- **Date:** 2026-12-06
- **Status:** Accepted
- **Context:** The official Analyzer Technologies Challenge 2 specification is the authoritative source of truth for schemas, input formats, and evaluation criteria, and is currently absent from the workspace.
- **Decision:** Mark all specification-dependent requirements, JSON schemas, field names, and evaluation metrics as `AWAITING SPECIFICATION REVIEW` / `[CONFIRMATION REQUIRED]` across all project and architecture docs.
- **Consequences:** Avoids rework and fabricated contracts; places `TIS-002B` in `BLOCKED` status until the specification is provided.

## ADR-004: Separation of Executable Tests and Test Evidence Documentation
- **Date:** 2026-12-06
- **Status:** Accepted
- **Context:** Maven requires executable Java tests under `src/test/java/`, while project governance requires phase-wise test plans and verification evidence under `tests/phase-XX/`.
- **Decision:** Keep all executable JUnit 5 / Mockito / Spring Boot tests exclusively in `src/test/java/` and store phase test plans, checklists, and execution evidence summaries in `tests/phase-XX/`. Never create non-executable duplicate Java test classes in `tests/`.
- **Consequences:** Clean Maven test execution without duplicate or ignored test files, paired with structured phase-level auditability.

## ADR-005: Distinguish Confirmed Requirements, Proposed Enhancements, and Assumptions
- **Date:** 2026-12-06
- **Status:** Accepted
- **Context:** During Phase 1 business analysis, desirable engineering capabilities (e.g., OCR image preprocessing, PDF layout heuristics, section segmentation, processing status metadata) emerged alongside baseline requirements.
- **Decision:** Classify every requirement in `REQUIREMENTS.md` explicitly as `Confirmed (Baseline)`, `Confirmed — Detail/Schema Pending`, or `Proposed Enhancement`, and separate all assumptions and open questions into dedicated sections.
- **Consequences:** Prevents scope creep during MVP implementation and gives stakeholders a clear checklist of what requires official confirmation versus optional value-add.

## ADR-006: MVP Scope Prioritization for Challenge Delivery
- **Date:** 2026-12-06
- **Status:** Accepted
- **Context:** Enterprise document intelligence systems can expand into web UIs, databases, async job queues, and ERP integrations, which could jeopardize challenge delivery within deadlines.
- **Decision:** Restrict MVP scope to a stateless REST backend covering document upload, validation, PDFBox/POI/Tesseract parsing, normalization, pump & bid condition extraction, Jakarta Validation, structured JSON output, and consistent error handling. Defer web UI, database persistence, async queues, and CRM/ERP integration to Post-MVP.
- **Consequences:** Keeps delivery focused, testable, and aligned with the core modular monolithic architecture.

## ADR-007: Provenance-First Extraction and Zero Fabrication for Missing Values
- **Date:** 2026-12-06
- **Status:** Accepted
- **Context:** Pump tenders frequently omit optional parameters or present ambiguous/conflicting values across pages and sheets. Incorrectly guessed technical values (head, flow, pressure, materials) or missed bid deadlines create severe engineering and commercial risk.
- **Decision:** Require all parsers and extractors to retain source provenance (document, page, or sheet/row/cell) and represent missing or ambiguous values explicitly without fabricating defaults.
- **Consequences:** Sales Engineers can rapidly audit extracted outputs against original tender pages, improving trust and safety.
