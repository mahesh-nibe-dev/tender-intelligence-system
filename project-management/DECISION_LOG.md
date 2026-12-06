# Decision Log: Tender Intelligence System (TIS)

This log records architectural, technical, and governance decisions. Proposed technical choices are clearly distinguished from officially confirmed requirements.

---

## ADR-001: Modular Monolith Architecture Instead of Microservices
- **Decision ID:** ADR-001
- **Decision:** Implement TIS as a single modular monolithic application (`com.tis.tenderintelligence`) rather than microservices, Kafka, Redis, or Kubernetes.
- **Status:** `ACCEPTED`
- **Reason:** Document ingestion, parsing, normalization, extraction, validation, and JSON serialization execute cleanly in-process with lower latency, simpler debugging, and manageable scope for a student developer within the challenge timeline.
- **Alternatives Considered:** Event-driven microservices with Kafka/Redis; serverless functions. Rejected due to unnecessary operational complexity and network overhead.
- **Consequences:** Single deployable artifact, deterministic error handling, strict package boundaries required to avoid tight coupling.
- **Dependencies:** None.

## ADR-002: Java 21 and Spring Boot 3 Backend
- **Decision ID:** ADR-002
- **Decision:** Use Java 21 (LTS) and Spring Boot 3.x as the backend application runtime and framework.
- **Status:** `ACCEPTED`
- **Reason:** Strong typing, mature ecosystem for enterprise document processing (PDFBox, POI), built-in multipart upload handling, Jackson/Jakarta Validation integration, and Spring Boot Test support.
- **Alternatives Considered:** Python (FastAPI) or Node.js. Not selected because Java 21 + Spring Boot 3 is the designated backend stack.
- **Consequences:** Requires Java 21 JDK in development/evaluation environments; benefits from predictable compile-time safety.
- **Dependencies:** Java 21 JDK (`TIS-004`).

## ADR-003: Apache Maven Build System
- **Decision ID:** ADR-003
- **Decision:** Use Apache Maven (`pom.xml`) for dependency management, build lifecycle, and test execution (`mvn test`, `mvn verify`).
- **Status:** `ACCEPTED`
- **Reason:** Standard Spring Boot build tooling with conventional `src/main/java` and `src/test/java` layout and straightforward dependency resolution.
- **Alternatives Considered:** Gradle. Rejected to keep build configuration simple and conventional.
- **Consequences:** Predictable CI/local builds; `pom.xml` deferred until Phase 03 authorization.
- **Dependencies:** Maven 3.9+ (`TIS-004`).

## ADR-004: Apache PDFBox for PDF Text Extraction and Page Rendering
- **Decision ID:** ADR-004
- **Decision:** Use Apache PDFBox for native PDF text extraction, per-page text density inspection, and raster rendering for scanned pages.
- **Status:** `ACCEPTED`
- **Reason:** Pure-Java Apache-licensed library supporting both text extraction and PDF-to-image rendering without native PDF dependencies.
- **Alternatives Considered:** iText (AGPL licensing concerns), Apache Tika (wraps PDFBox with extra weight). Rejected to avoid licensing friction and unnecessary transitive dependencies.
- **Consequences:** Layout-heavy tables may require custom sorting/line grouping (`FR-08`) in Phase 05.
- **Dependencies:** `TIS-006`, `TIS-008`.

## ADR-005: Apache POI for Excel Processing (`.xlsx` and `.xls`)
- **Decision ID:** ADR-005
- **Decision:** Use Apache POI (`XSSF` and `HSSF`) for reading `.xlsx` and `.xls` tender spreadsheets.
- **Status:** `ACCEPTED`
- **Reason:** Industry-standard Java library for both OOXML and legacy binary Excel formats with cell/row/sheet provenance and safe formula evaluation without macro execution.
- **Alternatives Considered:** FastExcel / EasyExcel (primarily `.xlsx`-focused, weaker `.xls` support). Rejected because tenders frequently include legacy `.xls` files.
- **Consequences:** Must iterate/dispose workbooks carefully to bound memory on large spreadsheets.
- **Dependencies:** `TIS-007`.

## ADR-006: Tesseract OCR for Scanned Documents (Subject to Environment Compatibility)
- **Decision ID:** ADR-006
- **Decision:** Use Tesseract OCR (via configurable Java wrapper or CLI integration) for scanned/image-based PDF pages, subject to target environment binary/`tessdata` compatibility.
- **Status:** `PROPOSED`
- **Reason:** Mature open-source OCR engine capable of offline execution without paid cloud OCR APIs or external LLM dependencies.
- **Alternatives Considered:** Cloud OCR APIs (AWS Textract, Google Document AI) or paid LLMs. Rejected due to external network/credential/cost dependencies.
- **Consequences:** Requires native Tesseract installation and externalized `tessdata` path configuration (`RSK-T10`); OCR quality depends on scan DPI and preprocessing.
- **Dependencies:** Host Tesseract binary + `eng` `tessdata` (`TIS-008`, `OQ-09`).

## ADR-007: Jackson for JSON Serialization and Jakarta Validation for DTO Validation
- **Decision ID:** ADR-007
- **Decision:** Use Jackson for JSON serialization/deserialization and Jakarta Validation (`jakarta.validation`) for output/DTO constraint verification.
- **Status:** `ACCEPTED`
- **Reason:** Native Spring Boot defaults with declarative annotations, strict type mapping, and deterministic validation before returning API responses.
- **Alternatives Considered:** Gson + manual `if/else` validation. Rejected to stay idiomatic within Spring Boot 3.
- **Consequences:** Final DTO annotations and Jackson field mappings remain provisional until official JSON schema confirmation (`OQ-02`).
- **Dependencies:** `OQ-02`, `TIS-012`.

## ADR-008: JUnit 5, Mockito, and Spring Boot Test for Automated Testing
- **Decision ID:** ADR-008
- **Decision:** Use JUnit 5, Mockito, and Spring Boot Test (`MockMvc`) with executable tests under `src/test/java/` and phase evidence under `tests/phase-XX/`.
- **Status:** `ACCEPTED`
- **Reason:** Standard Spring Boot 3 testing stack supporting fast isolated unit tests (mocked OCR/parsers) and full controller-to-service integration tests without external services.
- **Alternatives Considered:** TestNG or duplicating test stubs in `tests/`. Rejected to preserve Maven conventions and avoid non-executable test clutter.
- **Consequences:** Clean automated verification via `mvn test` / `mvn verify` starting in Phase 03.
- **Dependencies:** `TIS-004` through `TIS-014`.

## ADR-009: REST API as Proposed Application Interface
- **Decision ID:** ADR-009
- **Decision:** Expose TIS functionality through a stateless Spring Boot REST API accepting multipart document uploads and returning structured JSON.
- **Status:** `PROPOSED`
- **Reason:** Aligns with Spring Boot Web capabilities, Postman testing, and downstream integration by Sales Engineers/tools, while remaining provisional until `OQ-04` and `OQ-05` are confirmed.
- **Alternatives Considered:** CLI-only Java application or interactive web UI. CLI may be added later as a thin wrapper if mandated; web UI deferred to Post-MVP.
- **Consequences:** Exact endpoint URIs, multipart field names, and single vs. multi-file payload rules must NOT be frozen until `OQ-05` is confirmed.
- **Dependencies:** `OQ-04`, `OQ-05`, `TIS-003`.

## ADR-010: Defer Code (`pom.xml`, `src/`) and Freeze Official Contracts Only After Specification Confirmation
- **Decision ID:** ADR-010
- **Decision:** Defer Spring Boot initialization (`pom.xml`, `src/`) to Phase 03, mark unconfirmed Challenge 2 schemas/contracts as `[CONFIRMATION REQUIRED]`/`PENDING`, and enforce zero fabrication of missing tender values with mandatory source provenance.
- **Status:** `ACCEPTED`
- **Reason:** Prevents premature contract assumptions, rework, and silent engineering/commercial data fabrication (`RSK-B01`, `RSK-B03`).
- **Alternatives Considered:** Inventing a custom JSON schema and coding immediately. Rejected as a violation of source-of-truth project governance.
- **Consequences:** Phase 1 completes with documented assumptions (`TIS-002A`); official spec reconciliation (`TIS-002B`) remains `BLOCKED` until Challenge 2 brief is provided.
- **Dependencies:** `OQ-01`, `OQ-02`.

## ADR-011: Exact Output JSON Schema and API Contract Finalization
- **Decision ID:** ADR-011
- **Decision:** Lock final DTO field names, nesting, unit representation, missing-value markers, and HTTP endpoint paths/methods.
- **Status:** `PENDING`
- **Reason:** Cannot be decided responsibly without the official Analyzer Technologies Challenge 2 specification (`OQ-01`, `OQ-02`, `OQ-05`).
- **Alternatives Considered:** Freezing provisional conceptual schema from `INPUT_OUTPUT_SPECIFICATION.md`. Deferred to prevent rework.
- **Consequences:** Phase 2 architecture work can define modular components and data flow provisionally, but API contracts and DTO schemas must remain unfrozen until confirmation.
- **Dependencies:** `OQ-01`, `OQ-02`, `OQ-04`, `OQ-05`.


## ADR-012: Abstract OCR Behind an `OcrEngine` Interface (`ProcessBuilder` CLI vs. Tess4J)
- **Decision ID:** ADR-012
- **Decision:** Isolate Tesseract OCR invocation behind a narrow `OcrEngine` interface in `parser` (`TesseractOcrEngine`), deferring the choice between `ProcessBuilder` CLI execution and Tess4J JNI binding until Phase 03/05 host verification.
- **Status:** `PROPOSED`
- **Reason:** Allows offline unit/integration testing via Mockito mocks (`NFR-09`) and protects `ScannedPdfOcrParser` from native JNI vs. CLI portability differences across Windows/Linux environments.
- **Alternatives Considered:** Directly coupling `ScannedPdfOcrParser` to Tess4J static/native APIs. Rejected because it complicates offline tests and native troubleshooting.
- **Consequences:** Clean swap between CLI and Tess4J without changing upstream callers; requires host Tesseract validation in Phase 05.
- **Dependencies:** `ADR-006`, `RSK-T10`, `TIS-008`.

## ADR-013: Page-by-Page Hybrid PDF Routing (`PdfTextParser` + `ScannedPdfOcrParser`)
- **Decision ID:** ADR-013
- **Decision:** Inspect extractable character density per PDF page and route only low-text/image pages to `ScannedPdfOcrParser`, merging pages in `1..N` order.
- **Status:** `ACCEPTED`
- **Reason:** Real industrial tender PDFs frequently mix native digital text pages (commercial terms) with scanned vendor datasheets (`FR-04`, `RSK-T07`).
- **Alternatives Considered:** File-level binary routing (all-text vs. all-OCR). Rejected because it drops scanned pages inside mixed PDFs or degrades native text pages with unnecessary OCR noise.
- **Consequences:** Higher accuracy on mixed PDFs and lower OCR latency than running OCR across entire native PDFs.
- **Dependencies:** `FR-04`, `TIS-006`, `TIS-008`.

## ADR-014: Strategy Pattern for `DocumentParser` and Decoupled `model` vs. `dto` Layers
- **Decision ID:** ADR-014
- **Decision:** Use a `DocumentParser` strategy interface + `DocumentParserRouter` for format dispatch, and isolate internal domain models (`model`) from external JSON contracts (`dto`) via `OutputMappingService`.
- **Status:** `ACCEPTED`
- **Reason:** Enables clean addition of formats if `OQ-03` expands scope and keeps parsing/extraction decoupled from pending official JSON schema changes (`OQ-02`).
- **Alternatives Considered:** Returning domain entities directly from controllers. Rejected because `OQ-02` would force refactoring internal extractors whenever DTO field names change.
- **Consequences:** Minimal boilerplate mapping layer in `service`; high resilience to schema confirmation changes.
- **Dependencies:** `OQ-02`, `OQ-03`, `ADR-011`.

## ADR-015: Centralized `@RestControllerAdvice` and Isolated UUID Temp Storage
- **Decision ID:** ADR-015
- **Decision:** Route all exceptions through `GlobalExceptionHandler` (`TisException` hierarchy) and manage uploaded streams exclusively via UUID-named temp files deleted inside `try/finally`.
- **Status:** `ACCEPTED`
- **Reason:** Guarantees path-traversal protection (`NFR-05`), zero leaked temp files (`FR-02`), and uniform JSON error payloads (`FR-27`).
- **Alternatives Considered:** Per-controller try/catch blocks or keeping files under client filenames. Rejected due to duplicated error logic and security/cleanup risk.
- **Consequences:** Predictable `4xx`/`5xx` JSON error handling and deterministic disk cleanup across all failure paths.
- **Dependencies:** `FR-02`, `FR-27`, `NFR-05`.


## ADR-016: Inspect OOXML `.xlsx` Containers via JDK `ZipInputStream` in Phase 4
- **Decision ID:** ADR-016
- **Decision:** Validate `.xlsx` uploads in `FileTypeDetector` using JDK `java.util.zip.ZipInputStream` (checking for `[Content_Types].xml` and `xl/workbook.xml` entry names without decompressing XML bodies) instead of adding Apache POI in Phase 4.
- **Status:** `ACCEPTED`
- **Reason:** Checking only `PK` ZIP bytes is insufficient (plain `.zip` and `.docx` also start with `PK`), while adding Apache POI in Phase 4 would violate the Phase 4 dependency/parsing boundary. Inspecting entry headers via standard-library `ZipInputStream` avoids premature dependencies and mitigates zip-bomb/XXE risk.
- **Alternatives Considered:** Adding `poi-ooxml` early in Phase 4, or checking only the 4-byte `PK` header. Rejected to respect Phase 4–5 separation and stronger security.
- **Consequences:** `.xlsx` validation reliably distinguishes spreadsheets from plain ZIP/`.docx` files with zero extra dependencies; `.xls` remains validated by its 8-byte OLE2 magic header until Phase 05 Apache POI verifies BIFF streams.
- **Dependencies:** `FR-03`, `TIS-005`, `TIS-007`.

## ADR-017: In-Memory Bounded Validation Without Disk Temp Files in Phase 4
- **Decision ID:** ADR-017
- **Decision:** Perform Phase 4 upload validation strictly on bounded `MultipartFile` streams (`10MB` provisional max size enforced by Spring multipart + `UploadProperties`) without writing temporary files to disk.
- **Status:** `ACCEPTED`
- **Reason:** Phase 4 does not parse contents with PDFBox, POI, or Tesseract; avoiding premature disk writes eliminates temp-file cleanup failure modes and server path exposure while keeping `DocumentUploadService` ready for Phase 05 parser handoff.
- **Alternatives Considered:** Writing UUID temp files in Phase 4 and deleting immediately. Deferred to Phase 05 if parsers require `File`/`Path` access.
- **Consequences:** Zero orphaned temp files on disk in Phase 4; `TempFileStorageService` can be introduced cleanly in Phase 05 if needed.
- **Dependencies:** `FR-02`, `FR-05`, `TIS-005`.


## ADR-018: Separate Provisional `/api/v1/documents/parse` Endpoint Preserving Phase 4 Upload Contract
- **Decision ID:** ADR-018
- **Decision:** Introduce `POST /api/v1/documents/parse` via `DocumentParsingController` and `DocumentParsingService` rather than modifying the existing `POST /api/v1/documents/upload` response contract.
- **Status:** `ACCEPTED`
- **Reason:** Preserves 100% backward compatibility for Phase 4 validation clients and regression tests while exposing a clean parsing endpoint returning `DocumentParsingResponse` (`ParsedTextBlock` + `SourceLocation`).
- **Alternatives Considered:** Changing `/api/v1/documents/upload` response payload directly. Rejected to honor Phase 4 stability and clean separation.
- **Consequences:** Both `/upload` (validation only) and `/parse` (validation + raw parsing) coexist cleanly until Phase 10 integration.
- **Dependencies:** `TIS-005`, `TIS-006`, `TIS-007`.

## ADR-019: Use PDFBox 3.0.4 Mixed Memory Cache and POI 5.4.0 Read-Only File Loading with ZipSecureFile Defaults
- **Decision ID:** ADR-019
- **Decision:** Stage validated `MultipartFile` streams into isolated UUID temp files during parsing (`try/finally` deletion), open PDFs with PDFBox 3.0.4 `Loader.loadPDF(file, MemoryUsageSetting.setupMixed(...).streamCache)`, and open Excel files with POI 5.4.0 `WorkbookFactory.create(file, null, true)` without weakening `ZipSecureFile` limits.
- **Status:** `ACCEPTED`
- **Reason:** Avoids loading large PDFs/workbooks entirely into JVM heap, uses PDFBox 3.x APIs natively, preserves POI's built-in zip-bomb defense, and ensures deterministic cleanup of temp files on both success and failure.
- **Alternatives Considered:** Buffering full `byte[]` in memory or calling `ZipSecureFile.setMinInflateRatio(0)`. Rejected due to OOM and security risks.
- **Consequences:** Minimal disk footprint strictly inside `tis.parsing.temp-dir`, verified zero leftover files post-request.
- **Dependencies:** `NFR-01`, `FR-02`, `TIS-006`, `TIS-007`.
