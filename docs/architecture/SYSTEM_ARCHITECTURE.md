# System Architecture: Tender Intelligence System (TIS)

**Status:** Phase 2 Provisional Architecture — Complete Pending Official Challenge 2 Contract Freeze (`TIS-002B`)  
**Last Updated:** 2026-12-06  
**Phase:** Phase 02 — System Architecture  
**Base Package:** `com.tis.tenderintelligence`

> [!IMPORTANT]
> **Provisional Architecture Notice:** Per `ADR-010` and `ADR-011`, the modular monolithic structure and internal pipelines below are implementation-ready for Phase 03, while exact REST API routes, single vs. multi-file request payloads, and the final output JSON schema remain **provisional** pending official **Analyzer Technologies Challenge 2** confirmation (`OQ-01`–`OQ-05`).

---

## 1. Architectural Style & Rationale

TIS is designed as a **stateless, modular monolithic Spring Boot 3 application** running on **Java 21**.

### Why Modular Monolith?
- **Cohesive In-Process Pipeline:** Upload validation, document parsing, text normalization, domain extraction, validation, and JSON serialization execute deterministically within a single JVM process without network hops or distributed failure modes.
- **Strict Modularity:** Clear package and interface boundaries (`controller` → `service` → `parser` / `extractor` → `validation` → `dto`) allow parsers or extractors to evolve independently and be tested in isolation.
- **No Unnecessary Infrastructure:** Excludes microservices, Apache Kafka, Redis, Kubernetes, external LLMs, and database persistence for MVP (`ADR-001`, `ADR-006`).

---

## 2. High-Level System Architecture

```mermaid
flowchart TD
    Client["Sales Engineer / API Client (Postman, Downstream Tool)"]
    subgraph SpringBoot["TIS Modular Monolith (Java 21 / Spring Boot 3)"]
        Controller["controller: DocumentUploadController, DocumentParsingController, HealthController (Provisional)"]
        Exception["exception: GlobalExceptionHandler (@RestControllerAdvice)"]
        Validator["validation: FileValidationService, FileTypeDetector"]
        Service["service: DocumentUploadService, DocumentParsingService, TesseractCliOcrService"]
        ParserRouter["parser: DocumentParserFactory"]
        PdfParser["parser: PdfDocumentParser (Apache PDFBox 3.0.4)"]
        ExcelParser["parser: ExcelDocumentParser (Apache POI 5.4.0)"]
        Normalizer["extractor/util: TextNormalizer & UnitStandardizer (Phase 06)"]
        PumpExt["extractor: PumpRequirementExtractor (Phase 07)"]
        BidExt["extractor: BiddingConditionExtractor (Phase 08)"]
        DtoMapper["service/dto: OutputMapper & Jackson Serializer (Phase 09)"]
        Config["config: AppProperties, UploadProperties, ParsingProperties, OcrProperties"]
    end
    TempDir[("Isolated Temp Storage (UUID Files)")]
    Tesseract["Host Tesseract OCR + tessdata (eng)"]

    Client -->|"HTTP Multipart Upload"| Controller
    Controller -->|"Validates & Delegates"| Service
    Service --> Validator
    Service -->|"Writes & Deletes in finally"| TempDir
    Service --> ParserRouter
    ParserRouter --> PdfParser
    ParserRouter --> ExcelParser
    PdfParser -->|"Scanned pages via OcrService"| Tesseract
    PdfParser --> Normalizer
    ExcelParser --> Normalizer
    Normalizer --> PumpExt
    Normalizer --> BidExt
    PumpExt --> DtoMapper
    BidExt --> DtoMapper
    DtoMapper -->|"Jakarta Validation"| Validator
    Controller -->|"Structured JSON / Error DTO"| Client
    Controller -.->|"Exceptions"| Exception
    Config -.->|"Properties"| Service
    Config -.->|"Properties"| OcrParser
```

---

## 3. End-to-End Architectural Layers

1. **Client Interaction:** The Sales Engineer (or API client such as Postman) submits a tender document (`.pdf`, `.xlsx`, `.xls`, or scanned PDF) over HTTP and receives a structured JSON payload or standardized JSON error.
2. **REST API Layer (`controller`, `dto`):** Accepts multipart requests, binds external inputs to request contracts, delegates to the orchestration service, and returns `ResponseEntity` DTOs. *(Exact URI & single/multi-file contract provisional per `OQ-04`, `OQ-05`.)*
3. **Document Upload & Validation (`validation`, `service`):** Validates non-empty payload, configurable file size bounds (`OQ-07`), filename safety, and extension + magic-byte signature (`FR-03`, `FR-05`, `FR-06`) before persisting bytes to an isolated UUID temp file (`FR-02`).
4. **Document Parsing (`parser`):** Detects container type and per-page PDF text density (`FR-04`), dispatching to Apache PDFBox (`FR-07`), Apache POI (`FR-09`), or PDFBox + Tesseract OCR (`FR-11`) while recording source provenance (`document`, `page`/`sheet`/`row`/`cell`).
5. **Text Normalization (`extractor` / `util`):** Cleans whitespace, line breaks, and encoding anomalies while preserving original numeric precision and raw unit strings alongside standardized unit labels (`FR-14`, `FR-15`).
6. **Requirement Extraction (`extractor`):** Independent extraction modules identify pump-specific technical parameters per pump (`FR-17`–`FR-19`) and categorize bidding conditions (`FR-20`–`FR-21`), explicitly marking missing or conflicting values without fabrication.
7. **Output Validation (`validation`):** Executes Jakarta Validation (`jakarta.validation.Validator`) and domain integrity checks (`FR-23`) before serialization.
8. **JSON Response Generation (`dto`, Jackson):** Maps internal `model` objects to provisional response DTOs (`OQ-02`), serializes UTF-8 JSON via Jackson (`FR-25`), and deletes temporary files in a `finally` block (`FR-02`).

---

## 4. Security & Operational Guardrails

- **Path Traversal Isolation:** Client filenames are sanitized for metadata/logging only and never used in filesystem paths; temp files use `UUID.randomUUID()` inside a dedicated directory.
- **Magic-Byte Verification:** Container signatures (`%PDF-`, OOXML `PK`, OLE2) are checked before any parser runs.
- **No Macro/Script Execution:** Apache POI and PDFBox operate strictly in read-only data extraction mode.
- **Bounded Memory & Cleanup:** PDFs are processed page-by-page; rendered OCR images and temp files are released deterministically via `try/finally`.
- **Sensitive Data Hygiene:** Full tender text and uploaded binary contents are never logged at `INFO` or `ERROR` levels (`NFR-05`).

---

## 5. Deployment Architecture (MVP Practical Setup)

Designed for straightforward execution by a student developer during evaluation and interview demonstration without unnecessary cloud or container orchestration:

### 5.1 Local Development & Evaluation Deployment
- **Packaging:** Standard Spring Boot executable JAR built via Maven (`mvn clean package`).
- **Runtime Prerequisites:**
  - Java 21 LTS JDK/JRE
  - Tesseract OCR native binary (`tesseract`) + `eng` `tessdata` installed on the host OS (only required when OCR executes; unit tests mock `OcrEngine` for offline CI/builds)
- **Configuration:** Externalized via `src/main/resources/application.yml` with environment-variable or profile overrides (`TIS_TEMP_DIR`, `TIS_UPLOAD_MAX_SIZE`, `TIS_OCR_TESSDATA_PATH`, `TIS_OCR_DPI`)—zero hardcoded machine paths.
- **Startup:** `java -jar target/tender-intelligence-system-<version>.jar` or `mvn spring-boot:run`.

### 5.2 Optional Containerization (Conditional)
- **Docker (Optional — Deferred Unless Needed):** A simple single-container `Dockerfile` (Java 21 JRE + `tesseract-ocr` + `tesseract-ocr-eng`) may be added in Phase 12 **only if** evaluator environment parity requires bundled native Tesseract. No multi-container Compose, Kubernetes, Kafka, or Redis is justified for MVP.

---

## 6. Unresolved Phase 1 Questions Affecting Architecture

| Question | Architectural Impact | Current Handling |
|---|---|---|
| `OQ-01`, `OQ-02` | Exact output JSON schema & field names | Isolate `dto` mapping from `model` so final DTO schema can lock cleanly in Phase 09 without rewriting `parser` or `extractor` |
| `OQ-03` | Additional input formats (`.docx`, `.csv`, images) | Design `DocumentParser` strategy interface + `DocumentParserRouter` for open-closed extension |
| `OQ-04`, `OQ-05` | Single vs. multi-file upload, exact URI, auth | Keep `controller` thin and provisional; core `service` operates on clean `DocumentSource` inputs |
| `OQ-07` | Max file size, page count, latency, concurrency | Externalize all limits in `@ConfigurationProperties`; keep processing stateless and thread-safe |
| `OQ-08`, `OQ-09` | Unit conversion, multilingual OCR, encrypted PDFs | Preserve raw + normalized fields (`OQ-08`); externalize OCR language & fail fast on encryption (`OQ-09`) |
