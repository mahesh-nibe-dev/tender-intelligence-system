# Architecture Guide: Tender Intelligence System (TIS)

**Status:** Phase 12 Final Implementation Architecture (`provisional-1.0` contract pending `TIS-002B`)

**Base Package:** `com.tis.tenderintelligence`

---

## 1. System Overview

The Tender Intelligence System (TIS) is a stateless HTTP backend that accepts industrial pump tender documents (`.pdf`, `.xlsx`, `.xls`), validates file authenticity, extracts raw text or cell values with exact origin metadata, normalizes text formatting and unit notation without numeric distortion, identifies per-pump engineering parameters and categorized bidding conditions, validates the combined response via Jakarta Bean Validation, and serializes structured JSON.

## 2. Architectural Style

TIS is implemented as a **layered, modular monolith** running on Java 21 and Spring Boot 3.5.9:
- **In-Process Determinism:** All 7 pipeline stages run sequentially inside one JVM request thread with no external database, message broker, or remote LLM dependencies.
- **Immutable Data Contracts:** Inter-stage models and DTOs use Java `record` types with defensive `List.copyOf` / unmodifiable collections.
- **Strict Acyclic Layering (`AC-018`):** Sub-packages follow a strict top-down directed acyclic graph verified by `ArchitectureBoundariesTest`. `OcrEngine` lives in `parser` so `PdfDocumentParser` has zero reverse dependency on `service`, while `OcrService` in `service` extends `OcrEngine` for `TesseractCliOcrService`.

## 3. Package Responsibilities

| Package | Responsibility | Key Types |
|---|---|---|
| `config` | Validated external `@ConfigurationProperties` bindings | `AppProperties`, `UploadProperties`, `ParsingProperties`, `OcrProperties` |
| `controller` | Multipart HTTP endpoints (`POST`) | `TenderAnalysisController`, `DocumentParsingController`, `DocumentUploadController` |
| `health` | Service readiness endpoint | `HealthController` |
| `service` | Workflow orchestration, extraction coordination, JSON assembly, OCR CLI adapter | `TenderAnalysisService`, `DocumentParsingService`, `DocumentUploadService`, `HealthService`, `OcrService`, `TesseractCliOcrService`, `TextNormalizationService`, `PumpRequirementExtractionService`, `BiddingConditionExtractionService`, `StructuredJsonGenerationService` |
| `validation` | Upload size, filename traversal, extension, MIME, and container signature checks | `FileValidationService`, `FileTypeDetector` |
| `parser` | Document format routing, PDF/Excel parsing, lower-level OCR abstraction | `DocumentParser`, `DocumentParserFactory`, `PdfDocumentParser`, `ExcelDocumentParser`, `OcrEngine` |
| `normalizer` | Unicode/whitespace cleanup and non-converting unit label standardization | `WhitespaceNormalizer`, `UnitNormalizer` |
| `extractor` | Domain pattern matching for pump IDs, technical specs, and bidding clauses | `PumpIdentifierExtractor`, `PumpParameterExtractor`, `BiddingConditionExtractor` |
| `model` | Internal pipeline domain records and taxonomy enums | `ParsedDocument`, `NormalizedDocument`, `PumpExtractionResult`, `BiddingConditionExtractionResult`, `SourceLocation`, `ExtractionStatus` |
| `dto` | HTTP response records with Jakarta Bean Validation annotations | `TenderExtractionResponse`, `DocumentMetadata`, `ExtractionSummary`, `ExtractionWarning`, `UnresolvedItem`, `ErrorResponseDto`, `HealthResponseDto` |
| `exception` | Centralized `@RestControllerAdvice` mapping & domain `TisException` hierarchy | `GlobalExceptionHandler`, `ErrorCode`, `TisException`, `OutputValidationException`, `OcrUnavailableException`, etc. |

## 4. Processing Pipeline & Component Interactions

```mermaid
flowchart TD
    Client["HTTP Client (POST /api/v1/tenders/analyze)"]
    Ctrl["controller: TenderAnalysisController"]
    Svc["service: TenderAnalysisService"]
    ParseSvc["service: DocumentParsingService"]
    Val["validation: FileValidationService + FileTypeDetector"]
    Temp["Isolated Temp File (tis-parsing UUID)"]
    Factory["parser: DocumentParserFactory"]
    Pdf["parser: PdfDocumentParser (PDFBox 3.0.4)"]
    Excel["parser: ExcelDocumentParser (POI 5.4.0)"]
    OcrIf["parser: OcrEngine"]
    OcrImpl["service: TesseractCliOcrService (OcrService)"]
    Norm["service: TextNormalizationService (WhitespaceNormalizer + UnitNormalizer)"]
    PumpSvc["service: PumpRequirementExtractionService (PumpIdentifierExtractor + PumpParameterExtractor)"]
    BidSvc["service: BiddingConditionExtractionService (BiddingConditionExtractor)"]
    JsonSvc["service: StructuredJsonGenerationService (Validator + ObjectMapper)"]
    Ex["exception: GlobalExceptionHandler"]

    Client -->|"multipart file"| Ctrl
    Ctrl --> Svc
    Svc --> ParseSvc
    ParseSvc --> Val
    ParseSvc -->|"stages & deletes in finally"| Temp
    ParseSvc --> Factory
    Factory --> Pdf
    Factory --> Excel
    Pdf -->|"low-text pages"| OcrIf
    OcrImpl -.->|"implements"| OcrIf
    Svc --> Norm
    Svc --> PumpSvc
    Svc --> BidSvc
    Svc --> JsonSvc
    Ctrl -.->|"exceptions"| Ex
```

## 5. Data Flow Across Stages

1. `MultipartFile` → `DocumentUploadService` / `FileValidationService.validate(MultipartFile)` → `DocumentMetadata` (extension, signature, MIME, size validated).
2. `MultipartFile` → `DocumentParsingService.parseToParsedDocument(MultipartFile)` → `ParsedDocument` (`List<ParsedPage>`, `List<ParsedSheet>`, `List<ParsedTextBlock>`, `warnings`).
3. `ParsedDocument` → `TextNormalizationService.normalize(ParsedDocument)` → `NormalizedDocument` (`List<NormalizedTextBlock>` keeping `originalText`, `normalizedText`, `SourceLocation`, `ocrApplied`).
4. `NormalizedDocument` → `PumpRequirementExtractionService.extract(NormalizedDocument)` → `PumpExtractionResult`.
5. `NormalizedDocument` → `BiddingConditionExtractionService.extract(NormalizedDocument)` → `BiddingConditionExtractionResult`.
6. `(PumpExtractionResult, BiddingConditionExtractionResult)` → `StructuredJsonGenerationService.buildResponse(...)` → validated `TenderExtractionResponse`.

## 6. Error Handling

Every failure raises either a typed `TisException` subclass mapped through `ErrorCode` (`400`, `413`, `415`, `422`, `500`, `503`) or a Spring servlet/validation exception handled in `GlobalExceptionHandler`. Responses always use `ErrorResponseDto` (`timestamp`, `status`, `errorCode`, `message`, `path`) with stack traces and internal paths suppressed (`server.error.include-stacktrace: never`).

## 7. OCR Integration

`PdfDocumentParser` extracts embedded PDF text page-by-page using PDFBox `PDFTextStripper`. When a page contains fewer characters than `tis.parsing.min-text-chars-per-page` (default `20`), it checks `ocrEngine.isAvailable()`:
- If all pages require OCR and Tesseract is unavailable, `OcrUnavailableException` is thrown → HTTP `503 OCR_ENGINE_UNAVAILABLE`.
- If only some pages lack text (mixed PDF), digital text is returned with `ParsingStatus.PARTIAL_SUCCESS` and explicit page warnings.
- When available, `PDFRenderer` renders pages at safe bounded DPI (`maxImageWidth` × `maxImageHeight`), `TesseractCliOcrService` writes an isolated temp PNG, runs `tesseract <imgPath> stdout -l <lang>`, enforces `timeoutSeconds`, and flushes/deletes both the `BufferedImage` and temp PNG in `finally`.

## 8. Provenance Model

Every `ParsedTextBlock`, `NormalizedTextBlock`, `ExtractedParameter`, `BiddingCondition`, and `UnresolvedItem` carries an immutable `SourceLocation` (`@JsonInclude(NON_NULL)`):
- **PDF:** `SourceLocation.forPdfPage(pageNumber)` (`1`-based page index).
- **Excel:** `SourceLocation.forExcelCell(sheetName, rowNumber, columnNumber, cellReference)` (`1`-based row/column and Excel A1 reference).

## 9. Extraction Strategy & Design Decisions

- **Deterministic Extraction:** Regex/keyword rules + stateful pump/lot context tracking ensure reproducible outputs for identical inputs with zero external inference latency or hallucination risk.
- **Raw Numeric & Unit Preservation:** Normalization standardizes unit spelling (`KW` → `kW`, `Deg C` → `°C`, `m3/hr` → `m³/h`) without unit arithmetic conversion, preserving decimals (`150.00`), leading zeros (`007.50`), negatives (`-15.5`), ranges (`15-85`), and Indian commas (`5,00,000`).
- **Ambiguity & Conflict Representation:** Distinct values for the same single-valued parameter or bidding condition across locations are retained inside `conflictingValues` / `conflictingConditions` and marked `CONFLICTING` with warnings; unattributed or unclassified clauses are moved to `unresolvedItems` (`AMBIGUOUS`) rather than silently discarded.
- **Scope Separation & Leakage Guardrails:** `PumpParameterExtractor` excludes commercial/contractual/experience clauses before technical fallback matching, while `BiddingConditionExtractionService` preserves distinct lot/package/schedule qualifiers across both single-valued and multi-valued bidding conditions.
- **Provisional Schema (`provisional-1.0`):** Decouples internal domain models (`model`) from transport contracts (`dto`) so the official Analyzer Technologies Challenge 2 JSON format (`TIS-002B`) can be mapped cleanly without rewriting parsers or extractors.

## 10. JSON Generation & Validation

`StructuredJsonGenerationService` cross-checks document consistency (`fileName`, `format`, `parsingStatus`), computes `ExtractionSummary` counts (pumps, conditions, unresolved counts, conflicts, warnings), validates the assembled `TenderExtractionResponse` via Jakarta `Validator`, and raises `OutputValidationException` (`500 OUTPUT_VALIDATION_FAILED`) on any constraint violation.

## 11. Resource Lifecycle & Cleanup

- `FileValidationService` checks size, traversal characters, extension, magic bytes, and OOXML zip entry structure (`MAX_ZIP_ENTRIES_TO_INSPECT = 10_000`) directly on the multipart stream without saving permanent files.
- `DocumentParsingService` creates unique `tis-parse-*.ext` temp files under `tis.parsing.temp-dir` and deletes them in `finally` on both success and failure.
- `PdfDocumentParser` opens PDFs with `MemoryUsageSetting.setupMixed(pdfInMemoryThresholdBytes)` and explicitly calls `image.flush()` on every OCR page render.
- `TesseractCliOcrService` isolates each OCR image (`tis-ocr-*.png`), bounds stderr reads (`8192` bytes), forcibly kills timed-out subprocesses, and deletes temp PNG files in `finally`.
