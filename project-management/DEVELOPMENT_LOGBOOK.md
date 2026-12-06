# Development Logbook: Tender Intelligence System (TIS)

> [!CAUTION]
> **Logbook Rules:** Never delete previous entries. Never fabricate test results. Never claim code is working without executing it. Append new entries chronologically.

---

## Development Entry: 2026-12-06 00:32 IST

### Phase:
Phase 01: Requirement Analysis (Project Initialization & Governance Setup)

### Tasks Completed:
- Inspected the existing workspace (`c:\Users\Mahesh\Desktop\Tender Intelligence System`), confirming an empty directory with no prior files and no initialized Git repository.
- Created the complete `project-management/` documentation suite (`PROJECT_CHARTER.md`, `REQUIREMENTS.md`, `DEVELOPMENT_ROADMAP.md`, `TASK_TRACKER.md`, `DEVELOPMENT_LOGBOOK.md`, `DECISION_LOG.md`, `RISK_REGISTER.md`, `RELEASE_CHECKLIST.md`).
- Created the `docs/architecture/` and `docs/technical/` documentation placeholders and baseline architecture specifications.
- Created the `tests/` documentation structure (`tests/README.md` and `tests/phase-01/` through `tests/phase-11/`).
- Created root repository documentation (`README.md`) and `.gitignore`.
- Audited documentation cross-references for consistency across roadmap, task tracker, architecture, and testing plans.

### Files Created:
- `README.md`
- `.gitignore`
- `project-management/PROJECT_CHARTER.md`
- `project-management/REQUIREMENTS.md`
- `project-management/DEVELOPMENT_ROADMAP.md`
- `project-management/TASK_TRACKER.md`
- `project-management/DEVELOPMENT_LOGBOOK.md`
- `project-management/DECISION_LOG.md`
- `project-management/RISK_REGISTER.md`
- `project-management/RELEASE_CHECKLIST.md`
- `docs/architecture/SYSTEM_ARCHITECTURE.md`
- `docs/architecture/COMPONENT_DESIGN.md`
- `docs/architecture/DATA_FLOW.md`
- `docs/architecture/API_DESIGN.md`
- `docs/technical/TECHNOLOGY_STACK.md`
- `docs/technical/TESTING_STRATEGY.md`
- `tests/README.md`
- `tests/phase-01/README.md`
- `tests/phase-02/.gitkeep` through `tests/phase-11/.gitkeep`

### Files Modified:
- None (initial repository setup).

### Technical Decisions:
- **ADR-001:** Adopted a modular monolithic architecture (`com.tis.tenderintelligence`) for Java 21 / Spring Boot 3 rather than microservices or external message queues.
- **ADR-002:** Deferred `pom.xml` and `src/` creation to Phase 03 (`TIS-004`) to strictly honor the phased development roadmap and await the official Challenge 2 specification before finalizing dependencies and contracts.
- **ADR-003:** Marked all exact JSON schemas, additional document formats, and evaluation metrics in `REQUIREMENTS.md` and `API_DESIGN.md` as **AWAITING SPECIFICATION REVIEW** rather than inventing requirements.

### Tests Executed:
- Workspace inspection via PowerShell (`Get-ChildItem -Force`) — verified empty starting state.
- Documentation consistency check (cross-referencing created files against required project structure and phase definitions).
- No executable Java tests exist or were run yet (Phase 03 not started).

### Test Status:
NOT RUN (No executable code created in Phase 01 setup; documentation structure verified)

### Remaining Tasks:
- `TIS-002`: Obtain and analyze the official Analyzer Technologies Challenge 2 specification and finalize `REQUIREMENTS.md`.
- Complete Phase 02 (`TIS-003`) before requesting authorization to begin Phase 03 (`TIS-004`).

### Known Issues:
- Official Analyzer Technologies Challenge 2 specification document is not yet present in the repository, blocking completion of `TIS-002` and finalization of `API_DESIGN.md` and output JSON schemas.

### Next Recommended Action:
- Provide the official **Analyzer Technologies Challenge 2** specification (and any sample tender documents) to unblock `TIS-002` (Phase 01 Requirement Analysis).

### Git Status:
- Git repository is not yet initialized (`.git` directory absent); all created files are untracked on disk and awaiting user review/Git initialization and commit authorization.


---

## Development Entry: 2026-12-06 01:02 IST

### Phase:
Phase 01: Requirement Analysis

### Tasks Completed:
- Completed `TIS-002A` (Phase 1 Baseline Business & Requirements Analysis) without writing any Java implementation code.
- Authored problem analysis (business problem, need, target users, manual workflow, pain points, expected benefits) and MVP/Post-MVP/Out-of-Scope definitions in `REQUIREMENTS.md`.
- Defined 28 functional requirements (`FR-01` to `FR-28`) across all 12 functional areas with priorities, expected behaviors, acceptance criteria summaries, and explicit distinction between confirmed baseline items, spec-pending items, and proposed enhancements.
- Defined 9 non-functional requirements (`NFR-01` to `NFR-09`) marking unspecified numerical SLAs as `OPEN QUESTIONS`.
- Created `USER_WORKFLOWS.md` covering the primary Sales Engineer workflow, 5 alternative flows, and 10 failure scenarios.
- Created `INPUT_OUTPUT_SPECIFICATION.md` documenting input complexity, multi-page/multi-sheet/table/scan challenges, missing/ambiguous data rules, and conceptual output domains without inventing the official JSON schema.
- Created `ACCEPTANCE_CRITERIA.md` mapping verifiable acceptance criteria across all `FR-*` and `NFR-*` items.
- Updated `TASK_TRACKER.md`, `DECISION_LOG.md` (`ADR-005` through `ADR-007`), and `RISK_REGISTER.md` (separated into Technical Risks and Business & Project Risks).

### Files Created:
- `project-management/USER_WORKFLOWS.md`
- `project-management/INPUT_OUTPUT_SPECIFICATION.md`
- `project-management/ACCEPTANCE_CRITERIA.md`

### Files Modified:
- `project-management/REQUIREMENTS.md`
- `project-management/TASK_TRACKER.md`
- `project-management/DECISION_LOG.md`
- `project-management/RISK_REGISTER.md`
- `project-management/DEVELOPMENT_LOGBOOK.md`

### Technical Decisions:
- **ADR-005:** Separated confirmed baseline requirements, spec-pending items, proposed enhancements, assumptions, and open questions to prevent scope creep and assumption leakage.
- **ADR-006:** Scoped MVP strictly to a stateless Java 21 / Spring Boot 3 REST backend; deferred web UI, database persistence, async queues, and ERP/CRM integrations to Post-MVP.
- **ADR-007:** Enforced provenance-first extraction and zero fabrication for missing or ambiguous values.

### Tests Executed:
- `git status` and `git log -n 3 --oneline` — verified prior commit `4d16b9a` on `main` (`origin/main`) and clean working tree before Phase 1 edits.
- Documentation completeness and cross-reference consistency check across all Phase 1 files.
- No executable Java tests run (no code authored in Phase 1).

### Test Status:
NOT RUN (Phase 1 documentation deliverable; awaiting user review and official Challenge 2 specification)

### Remaining Tasks:
- `TIS-002B`: Confirm requirements, exact JSON output schema, additional input formats, and performance/accuracy SLAs against the official Analyzer Technologies Challenge 2 specification (`BLOCKED` pending official spec).
- Obtain user review and approval of Phase 1 before proceeding to Phase 02 (`TIS-003`).

### Known Issues:
- Official Analyzer Technologies Challenge 2 specification document is still absent from the repository; `OQ-01` through `OQ-09` remain open.

### Next Recommended Action:
- User reviews Phase 1 documentation (`REQUIREMENTS.md`, `USER_WORKFLOWS.md`, `INPUT_OUTPUT_SPECIFICATION.md`, `ACCEPTANCE_CRITERIA.md`), provides or confirms the official Challenge 2 specification (to unblock `TIS-002B`), and authorizes starting Phase 2.

### Git Status:
- Uncommitted local changes across 8 files in `project-management/`; awaiting user review and commit authorization.


---

## Development Entry: 2026-12-06 09:28 IST

### Phase:
Phase 01: Requirement Analysis (Audit, Open-Question Analysis, Consistency Review & Phase 1 Finalization)

### Tasks Completed:
- Conducted full repository audit of all 29 workspace files and Git history (`4d16b9a`, `9b72675`), confirming clean `main` branch and no official Challenge 2 specification file in the workspace.
- Analyzed `OQ-01` through `OQ-09` against existing repository evidence without fabricating answers, documenting proposed defaults, impacts, and blocking vs. non-blocking status in `REQUIREMENTS.md`.
- Upgraded `REQUIREMENTS.md` with complete 15-section structure, `P0`/`P1`/`P2` priorities, explicit `CONFIRMED_BASELINE`/`CONFIRMED_PENDING_SPEC`/`PROPOSED` statuses, verification methods, constraints, dependencies, and open-questions table.
- Expanded `USER_WORKFLOWS.md` to cover all 13 workflows (including conflicting information and extraction failure) with Actor, Preconditions, Input, Main Flow, Alternative Flow, Expected Output, and Error Handling.
- Enhanced `INPUT_OUTPUT_SPECIFICATION.md` with file validation rules, configurable size/page limits, text/OCR extraction strategies, provisional conceptual pump & bidding condition data models, provenance/ambiguity/conflict rules, and strict non-invention notice.
- Restructured `ACCEPTANCE_CRITERIA.md` with unique `AC-*` IDs separated into MVP (`P0`), Important Enhancements (`P1`/`P2`), and Criteria Awaiting Official Confirmation (`AC-201`–`AC-206`), marking all unimplemented runtime checks `NOT_IMPLEMENTED`.
- Updated `DECISION_LOG.md` (`ADR-001`–`ADR-011` with `ACCEPTED`/`PROPOSED`/`PENDING` status, alternatives, consequences, dependencies) and `RISK_REGISTER.md` (15 technical and business risks `RSK-T01`–`RSK-T12`, `RSK-B01`–`RSK-B03` with Probability/Impact/Mitigation/Status).
- Updated `DEVELOPMENT_ROADMAP.md` with a provisional **Phase 2 Readiness** section, updated `README.md` doc links, aligned `tests/phase-01/README.md`, and updated `TASK_TRACKER.md` (`TIS-002A` set to `AWAITING_USER_REVIEW`, `TIS-002B` set to `BLOCKED`).
- Fixed broken local `file:///...` links inside `REQUIREMENTS.md` and `ACCEPTANCE_CRITERIA.md` to portable repo-relative links.

### Files Created:
- None (no artificial files added).

### Files Modified:
- `project-management/REQUIREMENTS.md`
- `project-management/USER_WORKFLOWS.md`
- `project-management/INPUT_OUTPUT_SPECIFICATION.md`
- `project-management/ACCEPTANCE_CRITERIA.md`
- `project-management/DECISION_LOG.md`
- `project-management/RISK_REGISTER.md`
- `project-management/TASK_TRACKER.md`
- `project-management/DEVELOPMENT_ROADMAP.md`
- `project-management/DEVELOPMENT_LOGBOOK.md`
- `README.md`
- `tests/phase-01/README.md`

### Technical Decisions:
- Consolidated and formalized `ADR-001` through `ADR-011`, clearly marking Tesseract OCR (`ADR-006`) and REST API (`ADR-009`) as `PROPOSED` and final JSON schema/API contracts (`ADR-011`) as `PENDING` official Challenge 2 confirmation.

### Tests Executed:
- Repository audit and Git inspection (`git status`, `git branch -a`, `git log -n 5 --oneline`).
- Cross-document consistency, link integrity, ID uniqueness, and diff review across modified files.
- No Java application code or executable tests exist or were run in Phase 1.

### Test Status:
NOT RUN (Phase 1 documentation deliverable; consistency & link audit passed)

### Remaining Tasks:
- User review and sign-off on Phase 1 baseline documentation (`TIS-002A`).
- `TIS-002B`: Reconcile official Challenge 2 specification (`OQ-01`, `OQ-02`, and open confirmations) when provided.
- Proceed to Phase 02 (`TIS-003`) upon user authorization (keeping API contract and JSON schema provisional if `OQ-01`/`OQ-02` remain pending).

### Known Issues:
- Official Analyzer Technologies Challenge 2 specification is absent from the workspace, leaving `TIS-002B` (`OQ-01`, `OQ-02`) `BLOCKED`.
- `RISK_REGISTER.md` Risk IDs were standardized to `RSK-T01`–`RSK-T12` and `RSK-B01`–`RSK-B03`; references across Phase 1 docs align with this scheme.

### Next Recommended Action:
- User reviews Phase 1 deliverables, confirms or provides answers to `OQ-01`–`OQ-09`, and authorizes starting Phase 2 (System Architecture).

### Git Status:
- Uncommitted modifications in workspace; awaiting user review before staging/committing.


---

## Development Entry: 2026-12-06 09:38 IST

### Phase:
Phase 02: System Architecture & Technical Design

### Tasks Completed:
- Reviewed all Phase 1 requirements, workflows, provisional I/O specification, acceptance criteria, risks, and decisions before designing Phase 2.
- Completed modular monolithic system architecture (`SYSTEM_ARCHITECTURE.md`) with Mermaid system diagram, security guardrails, and practical local JAR + optional Docker deployment architecture.
- Completed backend, document-processing, extraction, and provisional data architecture (`COMPONENT_DESIGN.md`) detailing all 10 `com.tis.tenderintelligence.*` packages, strategy interfaces (`DocumentParser`, `OcrEngine`), hybrid PDF routing, independent pump & bid extractors, and decoupled `model` vs. `dto` structures.
- Completed `DATA_FLOW.md` with Mermaid sequence diagram, transformation stages, provenance immutability, zero-fabrication rules, and conflict retention.
- Updated `API_DESIGN.md` with provisional REST endpoints (`POST /api/v1/tenders/analyze` and `GET /api/v1/health`) explicitly keeping contracts and output JSON schemas unfrozen pending `OQ-01`, `OQ-02`, `OQ-04`, and `OQ-05`.
- Created `docs/architecture/ERROR_HANDLING.md` defining centralized `@RestControllerAdvice` handling (`GlobalExceptionHandler`), `TisException` hierarchy, HTTP mappings, `finally` temp-file cleanup, and safe logging rules with Mermaid flow diagram.
- Updated `TECHNOLOGY_STACK.md` and `TESTING_STRATEGY.md` (with Mermaid testing pyramid across Unit, Parser, Extractor, Controller, Integration, and End-to-End testing).
- Updated `DECISION_LOG.md` (`ADR-012`–`ADR-015`), `RISK_REGISTER.md` (`RSK-T13`, `RSK-T14`), `TASK_TRACKER.md` (`TIS-003` → `AWAITING_USER_REVIEW`), `DEVELOPMENT_ROADMAP.md`, and `README.md`.

### Files Created:
- `docs/architecture/ERROR_HANDLING.md`

### Files Modified:
- `docs/architecture/SYSTEM_ARCHITECTURE.md`
- `docs/architecture/COMPONENT_DESIGN.md`
- `docs/architecture/DATA_FLOW.md`
- `docs/architecture/API_DESIGN.md`
- `docs/technical/TECHNOLOGY_STACK.md`
- `docs/technical/TESTING_STRATEGY.md`
- `project-management/DECISION_LOG.md`
- `project-management/RISK_REGISTER.md`
- `project-management/TASK_TRACKER.md`
- `project-management/DEVELOPMENT_ROADMAP.md`
- `project-management/DEVELOPMENT_LOGBOOK.md`
- `README.md`

### Technical Decisions:
- **ADR-012 (`PROPOSED`):** Abstract Tesseract OCR behind `OcrEngine` interface (`ProcessBuilder` vs. Tess4J).
- **ADR-013 (`ACCEPTED`):** Page-by-page hybrid PDF routing (`PdfTextParser` + `ScannedPdfOcrParser`).
- **ADR-014 (`ACCEPTED`):** `DocumentParser` strategy pattern and decoupled `model` vs. `dto` mapping.
- **ADR-015 (`ACCEPTED`):** Centralized `@RestControllerAdvice` (`TisException`) and UUID temp-file isolation.

### Tests Executed:
- Cross-document link, ID uniqueness, and architecture consistency verification via PowerShell.
- Confirmed zero Java implementation code or `pom.xml` created.
- No executable code/unit tests run (`NOT RUN` — Phase 03 not started).

### Test Status:
NOT RUN (Phase 2 architecture design deliverable; documentation & consistency verification passed)

### Remaining Tasks:
- User review and approval of Phase 2 provisional architecture (`TIS-003`).
- `TIS-002B`: Reconcile official Analyzer Technologies Challenge 2 specification (`OQ-01`–`OQ-09`) before freezing `API_DESIGN.md` and output DTO schemas.
- Obtain explicit authorization before starting Phase 03 (`TIS-004`).

### Known Issues:
- Official Challenge 2 specification remains absent from workspace; exact API contract (`OQ-04`, `OQ-05`) and output JSON schema (`OQ-02`) remain provisional.

### Next Recommended Action:
- User reviews Phase 2 architecture documents, resolves `OQ-01`–`OQ-09` (if specification is available), and authorizes Phase 03 initialization (`TIS-004`).

### Git Status:
- Uncommitted Phase 1 & Phase 2 documentation changes in workspace; awaiting user review and commit authorization.


---

## Development Entry: 2026-12-06 09:42 IST

### Phase:
Phase 03: Project Initialization and Backend Foundation

### Tasks Completed:
- Initialized Maven Spring Boot project (`pom.xml`) using `spring-boot-starter-parent` `3.5.9`, Java 21 compiler release target (`--release 21`, `-Xlint:all`), `spring-boot-starter-web`, `spring-boot-starter-validation`, `spring-boot-starter-actuator`, and `spring-boot-starter-test`.
- Configured `src/main/resources/application.yml` with externalized environment variables (`TIS_APP_NAME`, `SERVER_PORT`, `LOG_LEVEL_ROOT`, `LOG_LEVEL_APP`), safe Actuator health settings (`show-details: never`), and stacktrace-free server error defaults.
- Implemented `TenderIntelligenceApplication.java` (`@SpringBootApplication`, `@ConfigurationPropertiesScan`), `AppProperties` (`@Validated` `@ConfigurationProperties`), `HealthController` (`GET /api/v1/health`), `HealthService`, `HealthResponseDto`, `ErrorResponseDto`, `ErrorCode`, and centralized `GlobalExceptionHandler` (`@RestControllerAdvice` with SLF4J logging).
- Implemented 7 executable tests across `TenderIntelligenceApplicationTests`, `HealthControllerTest` (`@WebMvcTest` + `@MockitoBean`), and `GlobalExceptionHandlerTest` (`@SpringBootTest` + `@AutoConfigureMockMvc`).
- Verified live application startup from `target/tender-intelligence-system-0.1.0-SNAPSHOT.jar` against `GET http://localhost:8080/api/v1/health` (`200 OK`) and `GET http://localhost:8080/api/v1/unknown-check` (`404 NOT_FOUND` structured JSON).
- Updated `README.md`, `docs/technical/TECHNOLOGY_STACK.md`, `project-management/TASK_TRACKER.md` (`TIS-004` → `VERIFIED`), and `project-management/DEVELOPMENT_ROADMAP.md`.

### Files Created:
- `pom.xml`
- `src/main/resources/application.yml`
- `src/main/java/com/tis/tenderintelligence/TenderIntelligenceApplication.java`
- `src/main/java/com/tis/tenderintelligence/config/AppProperties.java`
- `src/main/java/com/tis/tenderintelligence/dto/ErrorResponseDto.java`
- `src/main/java/com/tis/tenderintelligence/dto/HealthResponseDto.java`
- `src/main/java/com/tis/tenderintelligence/exception/ErrorCode.java`
- `src/main/java/com/tis/tenderintelligence/exception/GlobalExceptionHandler.java`
- `src/main/java/com/tis/tenderintelligence/health/HealthController.java`
- `src/main/java/com/tis/tenderintelligence/service/HealthService.java`
- `src/test/java/com/tis/tenderintelligence/TenderIntelligenceApplicationTests.java`
- `src/test/java/com/tis/tenderintelligence/health/HealthControllerTest.java`
- `src/test/java/com/tis/tenderintelligence/exception/GlobalExceptionHandlerTest.java`

### Files Modified:
- `README.md`
- `docs/technical/TECHNOLOGY_STACK.md`
- `project-management/TASK_TRACKER.md`
- `project-management/DEVELOPMENT_ROADMAP.md`
- `project-management/DEVELOPMENT_LOGBOOK.md`

### Technical Decisions:
- Selected Spring Boot `3.5.9` with `<maven.compiler.release>21</maven.compiler.release>` so compilation produces Java 21 bytecode while running cleanly on the host's Temurin JDK `25.0.4.1` runtime.
- Placed `/api/v1/health` in `health.HealthController` backed by `service.HealthService` and kept `controller/` and `util/` free of empty placeholder classes.
- Handled both `NoHandlerFoundException` and `NoResourceFoundException` in `GlobalExceptionHandler` with `spring.web.resources.add-mappings: false` so unknown paths consistently return `ErrorResponseDto` JSON.

### Tests Executed:
- `mvn clean test` (with `BypassSandbox: true` due to host Scoop Maven path outside sandbox) → `Tests run: 7, Failures: 0, Errors: 0, Skipped: 0`, 0 compiler warnings (`-Xlint:all`).
- `mvn clean package` → `Tests run: 7, Failures: 0, Errors: 0, Skipped: 0`, built `target/tender-intelligence-system-0.1.0-SNAPSHOT.jar`.
- Live runtime probe of `java -jar target/tender-intelligence-system-0.1.0-SNAPSHOT.jar`:
  - `GET http://localhost:8080/api/v1/health` → `200 OK` JSON `{"status":"UP","application":"tender-intelligence-system","timestamp":"..."}`
  - `GET http://localhost:8080/api/v1/unknown-check` → `404` JSON `ErrorResponseDto` (`errorCode: "NOT_FOUND"`).

### Test Status:
PASS (`7/7` tests passing across `mvn clean test` and `mvn clean package`, plus live HTTP health verification)

### Remaining Tasks:
- Obtain user review/sign-off for Phase 1–3 (`TIS-002A`, `TIS-003`) and official Challenge 2 spec reconciliation (`TIS-002B`) before locking upload/JSON contracts in Phase 04+.

### Known Issues:
- Host JDK is Temurin `25.0.4.1` (no separate JDK 21 installed on machine); `--release 21` enforces Java 21 language/bytecode compatibility cleanly.
- `TIS-002B` (official Challenge 2 specification) remains pending.

### Next Recommended Action:
- User reviews Phase 3 implementation, commits changes, and authorizes Phase 04 (`TIS-005` — Document Upload and Validation).

### Git Status:
- Phase 1 & 2 docs committed (`103040a`); uncommitted Phase 3 files (`pom.xml`, `src/`, and updated docs) in working tree (`target/` ignored via `.gitignore`); awaiting user commit authorization.


---

## Development Entry: 2026-12-06 10:01 IST

### Phase:
Phase 04: Document Upload and Validation

### Tasks Completed:
- Implemented `DocumentFormat` enum (`PDF`, `XLSX`, `XLS`), `UploadProperties` (`@Validated`, `tis.upload.max-file-size-bytes` = `10MB` provisional, `allowed-extensions`), and Spring multipart limits (`10MB` file / `12MB` request) in `application.yml`.
- Implemented `FileTypeDetector` checking `%PDF-` magic bytes, 8-byte OLE2 `.xls` header, and bounded `ZipInputStream` OOXML container verification (`[Content_Types].xml` + `xl/workbook.xml`) for `.xlsx` without adding Apache POI prematurely.
- Implemented `FileValidationService` enforcing missing/empty checks, configurable size bounds, filename & path-traversal rejection (`..`, `/`, `\`, null bytes, control chars), extension allow-list, signature-extension alignment, and supplementary MIME consistency checking.
- Extended `exception/` with `TisException`, `InvalidFileException`, `UnsupportedFileTypeException`, `FileSizeExceededException`, expanded `ErrorCode`, and updated `GlobalExceptionHandler` for upload/multipart exceptions (`400`, `413`, `415`, `500`).
- Implemented `DocumentUploadResponse`, `DocumentUploadService`, and `DocumentUploadController` (`POST /api/v1/documents/upload`) with zero disk temp files and safe SLF4J metadata logging.
- Added 25 new unit, Mockito, and MockMvc tests across `FileTypeDetectorTest`, `FileValidationServiceTest`, `DocumentUploadServiceTest`, and `DocumentUploadControllerTest`.
- Updated `README.md`, `API_DESIGN.md`, `COMPONENT_DESIGN.md`, `ERROR_HANDLING.md`, `TESTING_STRATEGY.md`, `ACCEPTANCE_CRITERIA.md`, `DECISION_LOG.md` (`ADR-016`, `ADR-017`), `RISK_REGISTER.md`, `TASK_TRACKER.md` (`TIS-005` → `VERIFIED`), and `DEVELOPMENT_ROADMAP.md`.

### Files Created:
- `src/main/java/com/tis/tenderintelligence/model/DocumentFormat.java`
- `src/main/java/com/tis/tenderintelligence/config/UploadProperties.java`
- `src/main/java/com/tis/tenderintelligence/exception/TisException.java`
- `src/main/java/com/tis/tenderintelligence/exception/InvalidFileException.java`
- `src/main/java/com/tis/tenderintelligence/exception/UnsupportedFileTypeException.java`
- `src/main/java/com/tis/tenderintelligence/exception/FileSizeExceededException.java`
- `src/main/java/com/tis/tenderintelligence/validation/FileTypeDetector.java`
- `src/main/java/com/tis/tenderintelligence/validation/FileValidationService.java`
- `src/main/java/com/tis/tenderintelligence/dto/DocumentUploadResponse.java`
- `src/main/java/com/tis/tenderintelligence/service/DocumentUploadService.java`
- `src/main/java/com/tis/tenderintelligence/controller/DocumentUploadController.java`
- `src/test/java/com/tis/tenderintelligence/validation/FileTypeDetectorTest.java`
- `src/test/java/com/tis/tenderintelligence/validation/FileValidationServiceTest.java`
- `src/test/java/com/tis/tenderintelligence/service/DocumentUploadServiceTest.java`
- `src/test/java/com/tis/tenderintelligence/controller/DocumentUploadControllerTest.java`

### Files Modified:
- `src/main/resources/application.yml`
- `src/main/java/com/tis/tenderintelligence/exception/ErrorCode.java`
- `src/main/java/com/tis/tenderintelligence/exception/GlobalExceptionHandler.java`
- `README.md`
- `docs/architecture/API_DESIGN.md`
- `docs/architecture/COMPONENT_DESIGN.md`
- `docs/architecture/ERROR_HANDLING.md`
- `docs/technical/TESTING_STRATEGY.md`
- `project-management/ACCEPTANCE_CRITERIA.md`
- `project-management/DECISION_LOG.md`
- `project-management/RISK_REGISTER.md`
- `project-management/TASK_TRACKER.md`
- `project-management/DEVELOPMENT_ROADMAP.md`
- `project-management/DEVELOPMENT_LOGBOOK.md`

### Technical Decisions:
- **ADR-016:** Validated `.xlsx` OOXML containers via JDK `ZipInputStream` (`[Content_Types].xml` + `xl/workbook.xml`) rather than adding Apache POI early in Phase 4.
- **ADR-017:** Performed bounded in-memory upload validation without writing temp files to disk in Phase 4.

### Tests Executed:
- `mvn clean test` (with `BypassSandbox: true`) → `Tests run: 32, Failures: 0, Errors: 0, Skipped: 0`, 0 compiler warnings (`-Xlint:all`).
- `mvn clean package` (with `BypassSandbox: true`) → `Tests run: 32, Failures: 0, Errors: 0, Skipped: 0`, built `target/tender-intelligence-system-0.1.0-SNAPSHOT.jar`.
- Live JAR runtime test on port `8085` (since an external PID `5616` held port `8080`) using `curl.exe`:
  - `GET /api/v1/health` → `200 OK`
  - `POST /api/v1/documents/upload` (synthetic `.pdf`, `.xlsx`, `.xls`) → `200 OK` (`SUCCESS`)
  - `POST /api/v1/documents/upload` (`.txt`) → `415` (`UNSUPPORTED_FILE_TYPE`)
  - `POST /api/v1/documents/upload` (spoofed `.pdf`) → `400` (`INVALID_FILE_SIGNATURE`).

### Test Status:
PASS (`32/32` automated tests passing + live `curl` endpoint verification passed)

### Remaining Tasks:
- Official Challenge 2 specification reconciliation (`TIS-002B`, `OQ-01`–`OQ-09`).
- Proceed to Phase 05 (`TIS-006`, `TIS-007`, `TIS-008` — PDFBox, Apache POI, Tesseract OCR parsers) upon user authorization.

### Known Issues:
- Legacy `.xls` signature validation verifies the 8-byte OLE2 Compound File header; full BIFF workbook stream validation awaits Apache POI in Phase 05.
- Official Challenge 2 upload contract, max file size (`OQ-07`), and final output schema (`OQ-02`) remain provisional.

### Next Recommended Action:
- User reviews Phase 4 implementation and docs, commits changes, and authorizes starting Phase 05 (Document Parsing).

### Git Status:
- Uncommitted Phase 4 source, test, and documentation changes in working tree; awaiting user commit authorization.


---

## Development Entry: 2026-12-06 12:03 IST

### Phase:
Phase 05: Document Parsing Engine

### Tasks Completed:
- Inspected host environment and confirmed Tesseract OCR is not installed (`PATH` and standard Windows install locations absent).
- Added Apache PDFBox `3.0.4` (`pdfbox`) and Apache POI `5.4.0` (`poi`, `poi-ooxml`) to `pom.xml`, preserving `ZipSecureFile` default security restrictions.
- Created parsing domain models (`ParsingStatus`, `SourceLocation`, `ParsedTextBlock`, `ParsedPage`, `ParsedSheet`, `ParsedDocument`), externalized configs (`ParsingProperties`, `OcrProperties` in `application.yml`), and domain exceptions (`CorruptedDocumentException`, `EncryptedDocumentException`, `DocumentParsingException`, `OcrUnavailableException`, `OcrProcessingException`).
- Implemented `PdfDocumentParser` using PDFBox 3.x (`Loader.loadPDF`, `MemoryUsageSetting.setupMixed`, `PDFTextStripper`, `PDFRenderer`), supporting multi-page digital extraction, low-text scanned-page detection, DPI/dimension capping, page limits, encrypted (`422`) and corrupted (`422`) detection.
- Implemented `ExcelDocumentParser` using POI `WorkbookFactory.create(file, null, true)` supporting `.xlsx` and `.xls`, multiple worksheets, strings/numbers/dates/booleans/formulas with safe fallback, blank-cell skipping, and `sheetName`/`rowNumber`/`columnNumber`/`cellReference` provenance.
- Implemented `OcrService` and `TesseractCliOcrService` (`ProcessBuilder` with explicit args, availability probe, bounded image dimensions, virtual-thread stream draining, timeout termination, isolated UUID temp PNG cleanup in `finally`, no content logging).
- Implemented `DocumentParserFactory`, `DocumentParsingService` (with isolated UUID temp staging deleted in `finally`), `DocumentParsingResponse`, and `POST /api/v1/documents/parse` (`DocumentParsingController`), preserving `POST /api/v1/documents/upload` untouched.
- Added 20 new JUnit 5 / Mockito / MockMvc tests (`PdfDocumentParserTest`, `ExcelDocumentParserTest`, `TesseractCliOcrServiceTest`, `DocumentParserFactoryTest`, `DocumentParsingControllerTest`).

### Files Created:
- `src/main/java/com/tis/tenderintelligence/model/ParsingStatus.java`
- `src/main/java/com/tis/tenderintelligence/model/SourceLocation.java`
- `src/main/java/com/tis/tenderintelligence/model/ParsedTextBlock.java`
- `src/main/java/com/tis/tenderintelligence/model/ParsedPage.java`
- `src/main/java/com/tis/tenderintelligence/model/ParsedSheet.java`
- `src/main/java/com/tis/tenderintelligence/model/ParsedDocument.java`
- `src/main/java/com/tis/tenderintelligence/config/ParsingProperties.java`
- `src/main/java/com/tis/tenderintelligence/config/OcrProperties.java`
- `src/main/java/com/tis/tenderintelligence/exception/CorruptedDocumentException.java`
- `src/main/java/com/tis/tenderintelligence/exception/EncryptedDocumentException.java`
- `src/main/java/com/tis/tenderintelligence/exception/DocumentParsingException.java`
- `src/main/java/com/tis/tenderintelligence/exception/OcrUnavailableException.java`
- `src/main/java/com/tis/tenderintelligence/exception/OcrProcessingException.java`
- `src/main/java/com/tis/tenderintelligence/service/OcrService.java`
- `src/main/java/com/tis/tenderintelligence/service/TesseractCliOcrService.java`
- `src/main/java/com/tis/tenderintelligence/parser/DocumentParser.java`
- `src/main/java/com/tis/tenderintelligence/parser/DocumentParserFactory.java`
- `src/main/java/com/tis/tenderintelligence/parser/PdfDocumentParser.java`
- `src/main/java/com/tis/tenderintelligence/parser/ExcelDocumentParser.java`
- `src/main/java/com/tis/tenderintelligence/dto/DocumentParsingResponse.java`
- `src/main/java/com/tis/tenderintelligence/service/DocumentParsingService.java`
- `src/main/java/com/tis/tenderintelligence/controller/DocumentParsingController.java`
- `src/test/java/com/tis/tenderintelligence/parser/PdfDocumentParserTest.java`
- `src/test/java/com/tis/tenderintelligence/parser/ExcelDocumentParserTest.java`
- `src/test/java/com/tis/tenderintelligence/parser/DocumentParserFactoryTest.java`
- `src/test/java/com/tis/tenderintelligence/service/TesseractCliOcrServiceTest.java`
- `src/test/java/com/tis/tenderintelligence/controller/DocumentParsingControllerTest.java`

### Files Modified:
- `pom.xml`
- `src/main/resources/application.yml`
- `src/main/java/com/tis/tenderintelligence/exception/ErrorCode.java`
- `README.md`, `docs/technical/TECHNOLOGY_STACK.md`, `docs/technical/TESTING_STRATEGY.md`, `docs/architecture/API_DESIGN.md`, `docs/architecture/COMPONENT_DESIGN.md`, `docs/architecture/SYSTEM_ARCHITECTURE.md`, `docs/architecture/DATA_FLOW.md`, `docs/architecture/ERROR_HANDLING.md`
- `project-management/ACCEPTANCE_CRITERIA.md`, `project-management/DECISION_LOG.md`, `project-management/RISK_REGISTER.md`, `project-management/TASK_TRACKER.md`, `project-management/DEVELOPMENT_ROADMAP.md`, `project-management/DEVELOPMENT_LOGBOOK.md`

### Technical Decisions:
- **ADR-018:** Added provisional `POST /api/v1/documents/parse` leaving Phase 4 `POST /api/v1/documents/upload` intact.
- **ADR-019:** Used PDFBox 3.0.4 `Loader.loadPDF` with `MemoryUsageSetting.setupMixed` and POI 5.4.0 `WorkbookFactory.create(file, null, true)` with `ZipSecureFile` defaults preserved.

### Tests Executed:
- `mvn clean test` → `Tests run: 52, Failures: 0, Errors: 0, Skipped: 0`, 0 compiler warnings (`-Xlint:all`).
- `mvn clean package` → `Tests run: 52, Failures: 0, Errors: 0, Skipped: 0`, built `target/tender-intelligence-system-0.1.0-SNAPSHOT.jar`.
- Live JAR test on port `8085` with programmatic PDF/XLSX/XLS fixtures:
  - `GET /api/v1/health` → `200 OK`
  - `POST /api/v1/documents/upload` → `200 OK` (Phase 4 regression)
  - `POST /api/v1/documents/parse` (digital `.pdf`, `.xlsx`, `.xls`) → `200 OK` with exact `SourceLocation` provenance
  - `POST /api/v1/documents/parse` (scanned `.pdf`) → `503 OCR_ENGINE_UNAVAILABLE`
  - Verified `0` leftover temp files in parsing temp directory.

### Test Status:
PASS (`52/52` automated tests + live HTTP verification passed; live host Tesseract OCR `NOT_RUN` due to missing Tesseract binary on machine)

### Remaining Tasks:
- Install Tesseract OCR (`tesseract` + `eng` `tessdata`) on target host/environment if live scanned-PDF OCR verification is required (`TIS-008`).
- Proceed to Phase 06 (`TIS-009` Text Normalization) upon user authorization.

### Known Issues:
- Tesseract OCR is not installed on this development machine (`RSK-T10`), so real Tesseract binary execution on scanned PDFs is not yet verified (`TIS-008` remains `IN_PROGRESS`).
- Official Challenge 2 schema and API contract confirmation (`TIS-002B`) remain pending.

### Next Recommended Action:
- User reviews Phase 5 deliverables (optionally installing Tesseract OCR to verify `TIS-008` live), commits changes, and authorizes Phase 06 (Text Normalization).

### Git Status:
- Uncommitted Phase 4 & Phase 5 source, test, and documentation changes in working tree; awaiting user commit authorization.


---

## Development Entry: 2026-12-06 12:16 IST

### Phase:
Phase 06: Text Normalization

### Tasks Completed:
- Inspected Phase 5 parsing models (`ParsedDocument`, `ParsedTextBlock`, `ParsedPage`, `ParsedSheet`, `SourceLocation`) and confirmed clean `main` branch (`be8ae22`).
- Created immutable normalized domain models `NormalizedTextBlock` (`originalText`, `normalizedText`, `source`, `ocrApplied`) and `NormalizedDocument`.
- Implemented `WhitespaceNormalizer` (Unicode NFC normalization, invisible char stripping, NBSP/Unicode space cleanup, CRLF/LF normalization, safe punctuation spacing, paragraph-boundary preservation).
- Implemented `UnitNormalizer` (conservative standardization for `kW`, `HP`, `GPM`, `m³/h`, `bar`, `PSI`, `rpm`, `°C` with zero physical conversion or numeric alteration).
- Implemented `TextNormalizationService` converting `ParsedDocument` → `NormalizedDocument` deterministically and idempotently while preserving `SourceLocation`, `ocrApplied` origin, warnings, and block boundaries.
- Created 13 JUnit 5 tests across `WhitespaceNormalizerTest` (5), `UnitNormalizerTest` (4), and `TextNormalizationServiceTest` (4), plus verified `TextNormalizationService` Spring context wiring in `TenderIntelligenceApplicationTests`.
- Updated `TASK_TRACKER.md` (`TIS-009` → `VERIFIED`), `DEVELOPMENT_ROADMAP.md`, `ACCEPTANCE_CRITERIA.md` (`AC-011` → `PASSED`), and created `tests/phase-06/PHASE_06_NORMALIZATION_TESTS.md`.

### Files Created:
- `src/main/java/com/tis/tenderintelligence/model/NormalizedTextBlock.java`
- `src/main/java/com/tis/tenderintelligence/model/NormalizedDocument.java`
- `src/main/java/com/tis/tenderintelligence/normalizer/WhitespaceNormalizer.java`
- `src/main/java/com/tis/tenderintelligence/normalizer/UnitNormalizer.java`
- `src/main/java/com/tis/tenderintelligence/service/TextNormalizationService.java`
- `src/test/java/com/tis/tenderintelligence/normalizer/WhitespaceNormalizerTest.java`
- `src/test/java/com/tis/tenderintelligence/normalizer/UnitNormalizerTest.java`
- `src/test/java/com/tis/tenderintelligence/service/TextNormalizationServiceTest.java`
- `tests/phase-06/PHASE_06_NORMALIZATION_TESTS.md`

### Files Modified:
- `src/test/java/com/tis/tenderintelligence/TenderIntelligenceApplicationTests.java`
- `project-management/TASK_TRACKER.md`
- `project-management/DEVELOPMENT_ROADMAP.md`
- `project-management/ACCEPTANCE_CRITERIA.md`
- `project-management/DEVELOPMENT_LOGBOOK.md`

### Technical Decisions:
- Used Unicode `Normalizer.Form.NFC` rather than `NFKC` so engineering symbols (`m³`, `µm`, `°C`, `±`, `≤`, `≥`, `×`, `Ω`, `₹`) remain intact.
- Placed `WhitespaceNormalizer` and `UnitNormalizer` in `normalizer/` and `TextNormalizationService` in `service/`, keeping Phase 4 (`/upload`) and Phase 5 (`/parse`) APIs unchanged until Phase 7–10 integration.
- Kept unit normalization strictly label-level with numeric/unit context guards (`16 BAR` → `16 bar` while preserving prose `BAR CHART`).

### Tests Executed:
- `mvn clean test` (with `BypassSandbox: true`) → `Tests run: 65, Failures: 0, Errors: 0, Skipped: 0`, 0 compiler warnings (`-Xlint:all`).
- `mvn clean package` (with `BypassSandbox: true`) → `Tests run: 65, Failures: 0, Errors: 0, Skipped: 0`, built `target/tender-intelligence-system-0.1.0-SNAPSHOT.jar`.
- Live runtime probe of `target/tender-intelligence-system-0.1.0-SNAPSHOT.jar` on port `8085`: `GET /api/v1/health` → `200 OK` (`{"status":"UP","application":"tender-intelligence-system",...}`).

### Test Status:
PASS (`65/65` automated tests + live application startup & health verification passed)

### Remaining Tasks:
- Phase 07 (`TIS-010`: Pump Requirement Extraction) and Phase 08 (`TIS-011`: Bidding Condition Extraction).
- Resolve `TIS-008` live Tesseract verification when Tesseract OCR is installed, and `TIS-002B` when official Challenge 2 spec is provided.

### Known Issues:
- Standalone `m3` (without `/h` or `/hr`) and uppercase `BAR` without numeric/unit context are intentionally not normalized to avoid false positives.
- Live host Tesseract OCR (`TIS-008`) remains unverified on this machine.

### Next Recommended Action:
- User reviews Phase 6 deliverables, commits changes, and authorizes Phase 07 (`TIS-010` — Pump Requirement Extraction).

### Git Status:
- Uncommitted Phase 6 source, test, and documentation changes in working tree; awaiting user commit authorization.


---

## Development Entry: 2026-12-06 12:32 IST

### Phase:
Phase 07: Pump Requirement Extraction

### Tasks Completed:
- Inspected repository structure, Phase 5–6 models/services, and clean `main` branch (`3cdf946`).
- Created immutable Phase 7 extraction models (`ExtractionStatus`, `PumpParameterType`, `ExtractedParameter`, `PumpRequirement`, `PumpExtractionResult`) reusing `SourceLocation`, `DocumentFormat`, and `ParsingStatus`.
- Implemented `PumpIdentifierExtractor` (supporting `P-101`, `P-102A`, `P-101A/B`, `PU-01`, `Pump #2`, pump descriptions, types, quantities, and duty/standby without confusing `API 610`, `IP55`, `SS316L`, or `400V/50Hz`).
- Implemented `PumpParameterExtractor` covering hydraulic, motor, assigned/unassigned material specifications, operating conditions, and additional technical specs while preserving raw numbers, leading zeros, negative values, ranges, and technical identifiers.
- Implemented `PumpRequirementExtractionService` handling Excel row label-value pairing, PDF line extraction, contextual pump association, ambiguous multi-pump isolation (`unresolvedParameters`), conflict detection (`CONFLICTING` preserving all candidates + sources), missing core field reporting, and `SourceLocation` provenance.
- Added 13 new JUnit 5 tests (`PumpIdentifierExtractorTest`, `PumpParameterExtractorTest`, `PumpRequirementExtractionServiceTest`) plus Spring context wiring verification in `TenderIntelligenceApplicationTests`.
- Updated `TASK_TRACKER.md` (`TIS-010` → `VERIFIED`), `DEVELOPMENT_ROADMAP.md`, `ACCEPTANCE_CRITERIA.md`, and created `tests/phase-07/PHASE_07_EXTRACTION_TESTS.md`.

### Files Created:
- `src/main/java/com/tis/tenderintelligence/model/ExtractionStatus.java`
- `src/main/java/com/tis/tenderintelligence/model/PumpParameterType.java`
- `src/main/java/com/tis/tenderintelligence/model/ExtractedParameter.java`
- `src/main/java/com/tis/tenderintelligence/model/PumpRequirement.java`
- `src/main/java/com/tis/tenderintelligence/model/PumpExtractionResult.java`
- `src/main/java/com/tis/tenderintelligence/extractor/PumpIdentifierExtractor.java`
- `src/main/java/com/tis/tenderintelligence/extractor/PumpParameterExtractor.java`
- `src/main/java/com/tis/tenderintelligence/service/PumpRequirementExtractionService.java`
- `src/test/java/com/tis/tenderintelligence/extractor/PumpIdentifierExtractorTest.java`
- `src/test/java/com/tis/tenderintelligence/extractor/PumpParameterExtractorTest.java`
- `src/test/java/com/tis/tenderintelligence/service/PumpRequirementExtractionServiceTest.java`
- `tests/phase-07/PHASE_07_EXTRACTION_TESTS.md`

### Files Modified:
- `src/test/java/com/tis/tenderintelligence/TenderIntelligenceApplicationTests.java`
- `project-management/TASK_TRACKER.md`
- `project-management/DEVELOPMENT_ROADMAP.md`
- `project-management/ACCEPTANCE_CRITERIA.md`
- `project-management/DEVELOPMENT_LOGBOOK.md`

### Technical Decisions:
- Reused `SourceLocation` directly across extraction outputs and preserved numeric values/ranges as exact `String`s (`numericValue`) alongside `rawValue` and `unit` so leading zeros (`007.50`) and precision (`0.0045`) are never altered.
- Grouped adjacent Excel label/value cells on the same `(sheetName, rowNumber)` while attaching the value cell's exact `SourceLocation` (`rowNumber`, `columnNumber`, `cellReference`).
- Kept existing REST upload (`/upload`) and parse (`/parse`) endpoints unchanged, exposing Phase 7 cleanly at service level (`PumpRequirementExtractionService`) until Phase 10 integration.

### Tests Executed:
- `mvn clean test` (`BypassSandbox: true`) → `Tests run: 78, Failures: 0, Errors: 0, Skipped: 0`, 0 compiler warnings (`-Xlint:all`).
- `mvn clean package` (`BypassSandbox: true`) → `Tests run: 78, Failures: 0, Errors: 0, Skipped: 0`, built `target/tender-intelligence-system-0.1.0-SNAPSHOT.jar` (`BUILD SUCCESS`).

### Test Status:
PASS (`78/78` tests passing; `mvn clean package` succeeded)

### Remaining Tasks:
- Phase 08 (`TIS-011` — Bidding Condition Extraction) and Phase 09 (`TIS-012` — Structured JSON Generation).
- Official Challenge 2 specification reconciliation (`TIS-002B`) and live host Tesseract OCR verification (`TIS-008`).

### Known Issues:
- Horizontal multi-column Excel matrices (multiple pump tags across columns on one header row) clear active single-pump context to prevent incorrect parameter assignment.
- Official Challenge 2 field names and output schema (`OQ-02`, `AC-204`) remain pending.

### Next Recommended Action:
- User reviews Phase 7 deliverables, commits changes, and authorizes Phase 08 (`TIS-011` — Bidding Condition Extraction).

### Git Status:
- Phase 7 deliverables committed on `main` (`dc7d811`).


---

## Development Entry: 2026-12-06 14:27 IST

### Phase:
Phase 08: Bidding Condition Extraction

### Tasks Completed:
- Inspected repository structure (`main` at `dc7d811`), Phase 5–7 models/services, and governance documents.
- Created Phase 8 immutable models (`BiddingConditionCategory`, `BiddingConditionType`, `BiddingCondition`, `BiddingConditionExtractionResult`) reusing `ExtractionStatus`, `SourceLocation`, `DocumentFormat`, and `ParsingStatus`.
- Implemented `BiddingConditionExtractor` covering Categories A–H (`BID_SECURITY`, `FINANCIAL_ELIGIBILITY`, `EXPERIENCE_QUALIFICATION`, `TECHNICAL_STATUTORY_ELIGIBILITY`, `SUBMISSION_DEADLINE`, `COMMERCIAL_CONDITIONS`, `CONTRACTUAL_CONDITIONS`, `OTHER_BIDDING_CONDITIONS`), preserving original text, numeric precision (`0.50%`, `2.00`, `5,00,000`), ranges (`12-16 weeks`), dates, and excluding pump technical specifications.
- Implemented `BiddingConditionExtractionService` providing section context tracking, Excel row-cell label pairing with cell `SourceLocation` retention, conservative deduplication with scope awareness (`Lot 1` vs `Lot 2`), conflict detection preserving all candidates + sources, ambiguity isolation (`unresolvedConditions`), and non-fabricated `missingCategories` reporting.
- Added 10 new JUnit 5 tests (`BiddingConditionExtractorTest`, `BiddingConditionExtractionServiceTest`) plus Spring wiring assertion in `TenderIntelligenceApplicationTests`.
- Updated `TASK_TRACKER.md` (`TIS-011` → `VERIFIED`), `DEVELOPMENT_ROADMAP.md`, `ACCEPTANCE_CRITERIA.md` (`AC-014` → `PASSED`), and created `tests/phase-08/PHASE_08_EXTRACTION_TESTS.md`.

### Files Created:
- `src/main/java/com/tis/tenderintelligence/model/BiddingConditionCategory.java`
- `src/main/java/com/tis/tenderintelligence/model/BiddingConditionType.java`
- `src/main/java/com/tis/tenderintelligence/model/BiddingCondition.java`
- `src/main/java/com/tis/tenderintelligence/model/BiddingConditionExtractionResult.java`
- `src/main/java/com/tis/tenderintelligence/extractor/BiddingConditionExtractor.java`
- `src/main/java/com/tis/tenderintelligence/service/BiddingConditionExtractionService.java`
- `src/test/java/com/tis/tenderintelligence/extractor/BiddingConditionExtractorTest.java`
- `src/test/java/com/tis/tenderintelligence/service/BiddingConditionExtractionServiceTest.java`
- `tests/phase-08/PHASE_08_EXTRACTION_TESTS.md`

### Files Modified:
- `src/test/java/com/tis/tenderintelligence/TenderIntelligenceApplicationTests.java`
- `project-management/TASK_TRACKER.md`
- `project-management/DEVELOPMENT_ROADMAP.md`
- `project-management/ACCEPTANCE_CRITERIA.md`
- `project-management/DEVELOPMENT_LOGBOOK.md`

### Technical Decisions:
- Reused `ExtractionStatus` (`EXTRACTED`, `MISSING`, `AMBIGUOUS`, `CONFLICTING`) and `SourceLocation` instead of creating redundant duplicate status/provenance models.
- Separated `BiddingConditionCategory` (A–H) from fine-grained `BiddingConditionType` with a `singleValued` flag so additive terms (multiple ISO certifications, statutory docs) coexist cleanly while differing single-valued terms (EMD amounts, deadlines, PBG %) trigger `CONFLICTING`.
- Guarded against false cross-extraction between pump specs, experience clauses vs contractual installation clauses, PBG validity vs bid security validity, and `"from bid opening"` anchors inside tender validity clauses.

### Tests Executed:
- `mvn clean test` (`BypassSandbox: true`) → `Tests run: 88, Failures: 0, Errors: 0, Skipped: 0`, 0 compiler warnings (`-Xlint:all`).
- `mvn clean package` (`BypassSandbox: true`) → `Tests run: 88, Failures: 0, Errors: 0, Skipped: 0`, built `target/tender-intelligence-system-0.1.0-SNAPSHOT.jar` (`BUILD SUCCESS` in `15.062 s`).

### Test Status:
PASS (`88/88` tests passing; `mvn clean package` succeeded)

### Remaining Tasks:
- Phase 09 (`TIS-012` — Structured JSON Generation) and Phase 10 (`TIS-013` — System Integration).
- Official Challenge 2 specification reconciliation (`TIS-002B`) and live host Tesseract OCR verification (`TIS-008`).

### Known Issues:
- Numerically equivalent currency formats across scales (`INR 5,00,000` vs `INR 5 lakh`) are not numerically converted during conflict checks because currency/unit conversion policy (`OQ-08`) is unconfirmed.
- Official Challenge 2 output JSON schema (`OQ-02`, `AC-205`) remains pending.

### Next Recommended Action:
- User reviews Phase 8 deliverables, commits changes, and authorizes Phase 09 (`TIS-012` — Structured JSON Generation) upon Challenge 2 schema confirmation.

### Git Status:
- Uncommitted Phase 8 source, test, and documentation changes in working tree; Phase 9 built cleanly on top without overwriting Phase 8.


---

## Development Entry: 2026-12-06 14:50 IST

### Phase:
Phase 09: Structured JSON Generation

### Tasks Completed:
- Inspected Phase 7 & 8 models, existing DTOs (`DocumentUploadResponse`, `DocumentParsingResponse`, `ErrorResponseDto`), `ErrorCode`, `GlobalExceptionHandler`, Jackson setup, and `pom.xml`.
- Added `ErrorCode.OUTPUT_VALIDATION_FAILED`, `ErrorCode.JSON_SERIALIZATION_FAILED`, and `OutputValidationException` extending `TisException` for HTTP `500` structured validation/serialization failures.
- Created provisional Phase 9 DTOs in `com.tis.tenderintelligence.dto`: `DocumentMetadata`, `ExtractionSummary`, `UnresolvedItem`, `ExtractionWarning`, and `TenderExtractionResponse` (`schemaVersion = "provisional-1.0"`).
- Implemented `StructuredJsonGenerationService` combining `PumpExtractionResult` and `BiddingConditionExtractionResult`, preserving exact `String` numeric/date values, nested conflicting candidates, `SourceLocation` provenance, deduplicating shared upstream pipeline warnings into `DOCUMENT_PIPELINE`, computing summary metrics, running Jakarta Bean Validation + domain integrity checks before serialization, and serializing via Spring Boot's Jackson `ObjectMapper`.
- Added 9 new JUnit 5 tests (`TenderExtractionResponseValidationTest`, `StructuredJsonGenerationServiceTest`) and updated `TenderIntelligenceApplicationTests`.
- Updated `TASK_TRACKER.md` (`TIS-012` → `VERIFIED` provisional contract), `DEVELOPMENT_ROADMAP.md`, `ACCEPTANCE_CRITERIA.md` (`AC-015` → `PARTIAL`), `INPUT_OUTPUT_SPECIFICATION.md` (Section 2.5), and created `tests/phase-09/PHASE_09_JSON_TESTS.md`.

### Files Created:
- `src/main/java/com/tis/tenderintelligence/exception/OutputValidationException.java`
- `src/main/java/com/tis/tenderintelligence/dto/DocumentMetadata.java`
- `src/main/java/com/tis/tenderintelligence/dto/ExtractionSummary.java`
- `src/main/java/com/tis/tenderintelligence/dto/UnresolvedItem.java`
- `src/main/java/com/tis/tenderintelligence/dto/ExtractionWarning.java`
- `src/main/java/com/tis/tenderintelligence/dto/TenderExtractionResponse.java`
- `src/main/java/com/tis/tenderintelligence/service/StructuredJsonGenerationService.java`
- `src/test/java/com/tis/tenderintelligence/dto/TenderExtractionResponseValidationTest.java`
- `src/test/java/com/tis/tenderintelligence/service/StructuredJsonGenerationServiceTest.java`
- `tests/phase-09/PHASE_09_JSON_TESTS.md`

### Files Modified:
- `src/main/java/com/tis/tenderintelligence/exception/ErrorCode.java`
- `src/test/java/com/tis/tenderintelligence/TenderIntelligenceApplicationTests.java`
- `project-management/TASK_TRACKER.md`
- `project-management/DEVELOPMENT_ROADMAP.md`
- `project-management/ACCEPTANCE_CRITERIA.md`
- `project-management/INPUT_OUTPUT_SPECIFICATION.md`
- `project-management/DEVELOPMENT_LOGBOOK.md`

### Technical Decisions:
- Isolated the provisional response contract in `com.tis.tenderintelligence.dto` (`TenderExtractionResponse` v`provisional-1.0`) reusing immutable Phase 7/8 models and `SourceLocation` without modifying Phase 7 or Phase 8 algorithms.
- Kept Jakarta Bean Validation (`@NotBlank`, `@NotNull`, `@Min(0)`, `@Valid`) permissive for legitimate `0`-pump, empty-condition, `MISSING`, `AMBIGUOUS`, and `CONFLICTING` outcomes while validating cross-result consistency, pump identity, and PDF/Excel `SourceLocation` provenance prior to Jackson serialization.
- Deduplicated shared upstream parsing/OCR warnings passed into both Phase 7 and Phase 8 results under `DOCUMENT_PIPELINE` while tagging engine-specific warnings separately.

### Tests Executed:
- `mvn clean test` (`BypassSandbox: true`) → `Tests run: 97, Failures: 0, Errors: 0, Skipped: 0`, 0 compiler warnings (`-Xlint:all`).
- `mvn clean package` (`BypassSandbox: true`) → `Tests run: 97, Failures: 0, Errors: 0, Skipped: 0`, built `target/tender-intelligence-system-0.1.0-SNAPSHOT.jar` (`BUILD SUCCESS` in `16.416 s`).

### Test Status:
PASS (`97/97` tests passing; `mvn clean package` succeeded)

### Remaining Tasks:
- Phase 10 (`TIS-013` — End-to-End System Integration), Phase 11 (`TIS-014` — QA), and Phase 12 (`TIS-015` — Release).
- Official Challenge 2 specification reconciliation (`TIS-002B`, `BLOCKED`) and live host Tesseract OCR verification (`TIS-008`).

### Known Issues:
- Official Challenge 2 JSON schema (`OQ-02`, `AC-205`) remains unconfirmed; current JSON layout (`"provisional-1.0"`) is internal/provisional.

### Next Recommended Action:
- User reviews Phase 8 and Phase 9 deliverables, commits changes, and authorizes Phase 10 (`TIS-013` — End-to-End System Integration).

### Git Status:
- Phase 8 and Phase 9 deliverables committed on `main` (`28d7e4b`).


---

## Development Entry: 2026-12-06 15:38 IST

### Phase:
Phase 10: System Integration

### Tasks Completed:
- Verified clean `main` repository state (`28d7e4b`), inspected all Phase 4–9 services/controllers/DTOs/exceptions, and verified 97/97 baseline regression tests.
- Added `DocumentParsingService.parseToParsedDocument(MultipartFile)` reusing Phase 4 validation, parser factory selection, isolated UUID temp-file staging, and `finally` cleanup without altering `POST /api/v1/documents/parse`.
- Implemented `TenderAnalysisService` orchestrating the complete pipeline: `DocumentParsingService.parseToParsedDocument` → `TextNormalizationService.normalize` → `PumpRequirementExtractionService.extract` & `BiddingConditionExtractionService.extract` → `StructuredJsonGenerationService.buildResponse`.
- Implemented `TenderAnalysisController` exposing `POST /api/v1/tenders/analyze` (`multipart/form-data`, parameter `file`) returning provisional `TenderExtractionResponse`.
- Added `TenderAnalysisServiceTest` (3 tests), `TenderAnalysisControllerTest` (2 tests), `TenderAnalysisIntegrationTest` (4 end-to-end tests across PDF, XLSX, XLS, mixed PDF `PARTIAL_SUCCESS`, empty valid PDF, invalid/corrupt files, and clean temp dir verification), and updated `TenderIntelligenceApplicationTests`.
- Updated `TASK_TRACKER.md` (`TIS-013` → `VERIFIED` provisional contract), `DEVELOPMENT_ROADMAP.md`, `ACCEPTANCE_CRITERIA.md` (`AC-015`, `AC-016` → `PASSED`), `API_DESIGN.md` (Section 2.4), and created `tests/phase-10/PHASE_10_INTEGRATION_TESTS.md`.

### Files Created:
- `src/main/java/com/tis/tenderintelligence/service/TenderAnalysisService.java`
- `src/main/java/com/tis/tenderintelligence/controller/TenderAnalysisController.java`
- `src/test/java/com/tis/tenderintelligence/service/TenderAnalysisServiceTest.java`
- `src/test/java/com/tis/tenderintelligence/controller/TenderAnalysisControllerTest.java`
- `src/test/java/com/tis/tenderintelligence/controller/TenderAnalysisIntegrationTest.java`
- `tests/phase-10/PHASE_10_INTEGRATION_TESTS.md`

### Files Modified:
- `src/main/java/com/tis/tenderintelligence/service/DocumentParsingService.java`
- `src/test/java/com/tis/tenderintelligence/TenderIntelligenceApplicationTests.java`
- `docs/architecture/API_DESIGN.md`
- `project-management/TASK_TRACKER.md`
- `project-management/DEVELOPMENT_ROADMAP.md`
- `project-management/ACCEPTANCE_CRITERIA.md`
- `project-management/DEVELOPMENT_LOGBOOK.md`

### Technical Decisions:
- Reused `DocumentParsingService` (via `parseToParsedDocument`) inside `TenderAnalysisService` so `FileValidationService`, `DocumentParserFactory`, isolated temp-file staging, OCR fallback handling, and `ParsedDocument.pages` metadata (`ocrApplied`) remain in a single place with zero duplication.
- Returned provisional `TenderExtractionResponse` (`provisional-1.0`) directly via `ResponseEntity<TenderExtractionResponse>` after Jakarta Validation & domain provenance validation in `StructuredJsonGenerationService.buildResponse`.

### Tests Executed:
- `mvn clean test` (`BypassSandbox: true`) → `Tests run: 106, Failures: 0, Errors: 0, Skipped: 0`, 0 compiler warnings (`-Xlint:all`).
- `mvn clean package` (`BypassSandbox: true`) → `Tests run: 106, Failures: 0, Errors: 0, Skipped: 0`, built `target/tender-intelligence-system-0.1.0-SNAPSHOT.jar` (`BUILD SUCCESS` in `21.306 s`).
- `git diff --check` (`BypassSandbox: true`) → exit code `0`.

### Test Status:
PASS (`106/106` tests passing; `mvn clean package` succeeded)

### Remaining Tasks:
- Phase 11 (`TIS-014` — Full QA Suite) and Phase 12 (`TIS-015` — Final Release).
- Official Challenge 2 specification reconciliation (`TIS-002B`, `BLOCKED`) and live host Tesseract OCR verification (`TIS-008`).

### Known Issues:
- Official Challenge 2 JSON schema and endpoint path (`OQ-02`, `OQ-04`, `OQ-05`) remain unconfirmed.
- Live Tesseract CLI execution (`TIS-008`) remains unverified on this host (Tesseract not installed locally).

### Next Recommended Action:
- User reviews Phase 10 deliverables, commits changes, and authorizes Phase 11 (`TIS-014` — Testing and Quality Assurance).

### Git Status:
- Uncommitted Phase 10 source, test, and documentation changes in working tree; awaiting user commit authorization.

---

## Phase 11 Entry (`TIS-014` — Full QA Suite, Defect Fixes & Verification)

**Date:** 2026-12-06
**Task ID:** `TIS-014`
**Status:** Completed (`VERIFIED`)

### Summary of Actions:
- Designed and added `src/test/java/com/tis/tenderintelligence/qa/PipelineEdgeCaseQaTest.java` (7 tests) and `src/test/java/com/tis/tenderintelligence/qa/EndToEndAndConcurrencyQaTest.java` (3 tests) covering security/validation edge cases, Excel/PDF parser edge cases, mocked OCR timeout cleanup, normalizer idempotency/precision, extraction isolation, multi-lot multi-valued bidding conditions, and 8-thread concurrent uploads (`AC-106`).
- Reproduced and fixed 2 genuine defects:
  1. `PumpParameterExtractor.java`: expanded `BIDDING_EXCLUSION` and tightened `isLikelyTechnicalKey` (`supply` matching) so commercial/experience clauses (e.g., `"Previous supply experience: 5 years mandatory"`, warranty, PBG, delivery period, retention) do not leak into `PumpRequirement.additionalRequirements`.
  2. `BiddingConditionExtractionService.java`: added `effectiveScopeToken(...)` across both `bucketKeyFor(...)` and `hasDistinctScopeQualifier(...)` so distinct lot/package/schedule qualifiers on multi-valued conditions (e.g., `Lot 1` vs `Lot 2` `INSPECTION_TESTING`) are preserved without false deduplication.
- Created `docs/PHASE_11_QA_REPORT.md` and updated `project-management/TASK_TRACKER.md` and `project-management/ACCEPTANCE_CRITERIA.md`.

### Verification Results:
- `mvn clean test` (`BypassSandbox: true`) -> `Tests run: 116, Failures: 0, Errors: 0, Skipped: 0`, 0 compiler warnings (`-Xlint:all`).
- `mvn clean package` (`BypassSandbox: true`) -> `Tests run: 116, Failures: 0, Errors: 0, Skipped: 0`, built `target/tender-intelligence-system-0.1.0-SNAPSHOT.jar`.
- `git diff --check` (`BypassSandbox: true`) -> exit code `0`.

### Remaining Tasks:
- Phase 12 (`TIS-015` — Final Documentation & Release Checklist).
- Official Challenge 2 schema reconciliation (`TIS-002B`, `BLOCKED`) and live host Tesseract execution (`TIS-008`, `IN_PROGRESS`).

### Git Status:
- Uncommitted working-tree changes across Phases 10–11; no commits or pushes performed.

---

## Phase 12 Entry (`TIS-015` — Final Documentation, Architecture Cleanup & Release Readiness)

**Date:** 2026-12-06
**Task ID:** `TIS-015`
**Status:** Completed (`VERIFIED`)

### Summary of Actions:
- Resolved `AC-018` package-level mutual dependency (`parser <-> service`) by introducing `com.tis.tenderintelligence.parser.OcrEngine`, extending `OcrService extends OcrEngine`, updating `PdfDocumentParser` to inject `OcrEngine`, and adding `ArchitectureBoundariesTest` to enforce acyclic package boundaries.
- Updated `README.md` from Phase 05 to the complete Phase 12 baseline covering overview, tech stack, architecture, project structure, prerequisites, setup, execution, API reference, `provisional-1.0` output format, testing, and known limitations.
- Created `docs/ARCHITECTURE.md`, `docs/API.md`, `docs/CONFIGURATION.md`, `docs/RELEASE_CHECKLIST.md`, and `docs/PHASE_12_FINAL_REPORT.md`.
- Audited documentation consistency across `README.md`, `docs/`, and `project-management/` (`RELEASE_CHECKLIST.md`, `ACCEPTANCE_CRITERIA.md`, `TASK_TRACKER.md`, `DEVELOPMENT_LOGBOOK.md`), preserving `TIS-008` (`IN_PROGRESS`) and `TIS-002B` (`BLOCKED`).

### Verification Results:
- `mvn clean test` (`BypassSandbox: true`) -> `Tests run: 117, Failures: 0, Errors: 0, Skipped: 0`, 0 compiler warnings (`-Xlint:all`).
- `mvn clean package` (`BypassSandbox: true`) -> `Tests run: 117, Failures: 0, Errors: 0, Skipped: 0`, built `target/tender-intelligence-system-0.1.0-SNAPSHOT.jar`.
- `git diff --check` (`BypassSandbox: true`) -> exit code `0`.

### Git Status:
- Uncommitted working-tree changes across Phases 10–12 on `main`; no commits or pushes performed.
