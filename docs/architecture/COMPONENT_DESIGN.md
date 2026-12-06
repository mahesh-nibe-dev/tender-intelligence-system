# Component Design: Tender Intelligence System (TIS)

**Status:** Phase 2 Provisional Design — Internal Modules Ready; DTO/API Contracts Provisional Pending `OQ-02`/`OQ-05`  
**Last Updated:** 2026-12-06  
**Base Package:** `com.tis.tenderintelligence`

---

## 1. Backend Package Architecture & Communication

```mermaid
flowchart LR
    C["controller"] --> S["service"]
    C --> DTO["dto"]
    S --> V["validation"]
    S --> P["parser"]
    S --> E["extractor"]
    S --> M["model"]
    S --> DTO
    P --> M
    E --> M
    E --> U["util"]
    V --> M
    V --> DTO
    Ex["exception"] --> DTO
    Cfg["config"] -.-> S
    Cfg -.-> P
    Cfg -.-> V
```

### Package Responsibilities & Strict Boundaries

| Package | Components (Planned) | Responsibility | Allowed Dependencies |
|---|---|---|---|
| `controller` | `DocumentUploadController`, `DocumentParsingController` *(implemented)*; `TenderController` *(planned Phase 10)* | Accept HTTP multipart requests, delegate to `service`, return `ResponseEntity<...>` | `service`, `dto` (never calls `parser` or `extractor` directly) |
| `service` | `HealthService`, `DocumentUploadService`, `DocumentParsingService`, `OcrService`, `TesseractCliOcrService` *(implemented)*; `TenderProcessingService`, `OutputMappingService` *(planned)* | Orchestrate upload/validation/parsing workflows, manage temp parsing files (`try/finally`), and run Tesseract CLI safely | `validation`, `parser`, `extractor`, `model`, `dto`, `config`, `exception` |
| `parser` | `DocumentParser`, `DocumentParserFactory`, `PdfDocumentParser`, `ExcelDocumentParser` *(implemented)* | Dispatch by `DocumentFormat`, extract PDF page text / render scanned pages for `OcrService`, and extract Excel workbook sheets/cells | `service` (`OcrService`), `model`, `config`, `exception` |
| `extractor` | `TextNormalizer`, `UnitNormalizer`, `PumpRequirementExtractor`, `BiddingConditionExtractor`, `SectionSegmenter` *(P1)* | Normalize text/units without altering numbers; independently extract pump parameters and bidding conditions with provenance | `model`, `util`, `exception` |
| `model` | `DocumentFormat`, `ParsingStatus`, `SourceLocation`, `ParsedTextBlock`, `ParsedPage`, `ParsedSheet`, `ParsedDocument` *(implemented)*; Phase 06–08 domain models *(planned)* | Pure internal domain objects carrying format, parsed content, and source provenance | Standard Java (plus Jackson `@JsonInclude` on `SourceLocation`) |
| `dto` | `HealthResponseDto`, `ErrorResponseDto`, `DocumentUploadResponse`, `DocumentParsingResponse` *(implemented)*; `TenderAnalysisResponse` *(planned)* | Public API serialization contracts (`Jackson` + `Jakarta Validation` annotations) | Jakarta Validation, Jackson, `model` |
| `validation` | `FileValidationService`, `FileTypeDetector` *(implemented)*; `OutputValidator` *(planned Phase 9)* | Validate uploaded file safety/format/size/signature in-memory (Phase 4) and run Jakarta `Validator` on response DTOs (Phase 9) | `dto`, `model`, `config`, `exception` |
| `exception` | `GlobalExceptionHandler`, `ErrorCode`, `TisException`, upload exceptions, `CorruptedDocumentException`, `EncryptedDocumentException`, `DocumentParsingException`, `OcrUnavailableException`, `OcrProcessingException` *(implemented)*; Phase 07–09 exceptions *(planned)* | Consistent domain exception hierarchy and centralized HTTP error translation | `dto` |
| `config` | `AppProperties`, `UploadProperties`, `ParsingProperties`, `OcrProperties` *(implemented)*; `JacksonConfig` *(planned)* | `@ConfigurationProperties` binding externalized limits, temp paths, and OCR settings | Spring Boot Config |
| `util` | `FilenameSanitizer`, `UnitPatternCatalog`, `NumericParserHelper` | Stateless pure helper functions with zero Spring/IO side effects | Standard Java |

---

## 2. Document Processing Architecture (`parser`)

### 2.1 Format Detection & Boundary Validation (Implemented in Phase 4)
1. `FileValidationService` verifies non-null, `size > 0`, `size <= uploadProperties.maxFileSizeBytes()` (`10MB` provisional default), strict filename safety (rejecting blank names, `..`, `/`, `\`, null bytes, and control characters), and extension allow-list (`pdf`, `xlsx`, `xls`).
2. `FileTypeDetector` inspects stream magic bytes and containers in memory (`ADR-016`, `ADR-017`) without creating disk temp files:
   - **PDF:** `%PDF-` magic header.
   - **XLSX:** ZIP local header (`PK`) + bounded `ZipInputStream` inspection confirming `[Content_Types].xml` and `xl/workbook.xml` exist (rejecting plain `.zip`/`.docx` containers without parsing workbook data).
   - **XLS:** 8-byte OLE2 header (`D0 CF 11 E0 A1 B1 1A E1`); full BIFF workbook stream validation awaits Phase 05 Apache POI.
3. `FileValidationService` treats `Content-Type` as supplementary evidence—allowing empty/`application/octet-stream` when extension + signature match, and rejecting explicit MIME contradictions (`MIME_TYPE_MISMATCH`).
4. In Phase 05+, `DocumentParserRouter` will select the format-specific `DocumentParser` implementation:

```java
// Conceptual interface design (Phase 03 implementation)
public interface DocumentParser {
    boolean supports(DocumentFormat format);
    ParsedDocument parse(Path tempFile, String sanitizedFilename);
}
```

### 2.2 Processing Strategies by Document Type

| Strategy | Component | Mechanics | Error Handling |
|---|---|---|---|
| **Text-Based PDF** | `PdfTextParser` | Opens PDF via `Loader.loadPDF(file)` (PDFBox); iterates pages `1..N`. Checks `PDFTextStripper` char count per page against `ocrProperties.minTextCharsPerPage`. Extracts page text tagged with `SourceReference(file, pageNumber)`. | `InvalidPasswordException` → `EncryptedDocumentException`; `IOException` → `CorruptedDocumentException` |
| **Scanned / Mixed PDF** | `PdfTextParser` + `ScannedPdfOcrParser` | If a page falls below the text threshold (or whole PDF has no text layer), `PDFRenderer` renders that page at `ocrProperties.dpi` (e.g., 300 DPI default configurable) to `BufferedImage`, passes to `OcrEngine`, tags with `pageNumber`, and disposes image memory immediately. Hybrid PDFs merge text + OCR pages in order `1..N`. | Missing binary/`tessdata` → `OcrUnavailableException` (`500`); page render failure → `OcrProcessingException`; configurable max page cap (`OQ-07`) |
| **Excel `.xlsx`** | `ExcelDocumentParser` (`XSSF`) | Opens OOXML workbook read-only via Apache POI (`WorkbookFactory` / `XSSFWorkbook`); skips hidden sheets if configured; evaluates formulas via `FormulaEvaluator` + `DataFormatter` without executing macros; emits row/cell segments tagged with `sheetName`, `rowIndex`, `cellRef`. | Malformed zip/OOXML → `CorruptedDocumentException`; encrypted OOXML → `EncryptedDocumentException` |
| **Excel `.xls`** | `ExcelDocumentParser` (`HSSF`) | Shares unified `ExcelDocumentParser` sheet/row/cell extraction pipeline using POI `Workbook` abstraction (`HSSFWorkbook`), ensuring identical provenance and formula formatting across `.xlsx` and `.xls`. | Malformed OLE2 stream → `CorruptedDocumentException` |

### 2.3 Normalization (`TextNormalizer` & `UnitNormalizer`)
- **Whitespace & Encoding Cleanup (`FR-14`):** Normalizes CRLF/LF, collapses redundant spaces/tabs, repairs hyphenated line wraps, and normalizes Unicode engineering symbols (`m3/h` / `m³/h`, `deg C` / `°C`) segment-by-segment so provenance (`page`/`sheet`/`row`) is never lost.
- **Numeric & Unit Preservation (`FR-15`):** Never modifies, rounds, or drops raw digits or ranges (`100-120`). Stores `originalValue` alongside standardized unit label.

---

## 3. Extraction Architecture (`extractor`)

Two **independent, stateless extraction modules** consume `NormalizedDocument` segments:

### 3.1 `PumpRequirementExtractor`
1. **Multiple Pump Identification (`FR-18`, `WF-05`):**
   - Scans segments for pump boundary indicators: equipment tags (`P-101`, `PU-01`, `Tag No.`), item numbers (`Item 1`, `Pump #2`), horizontal multi-column datasheet headers, or distinct Excel rows/sheets.
   - Creates isolated extraction contexts per detected pump so parameters never bleed across pumps.
   - If a tender contains only unnamed pump specs, groups them into a single provisional pump entry tagged with an ambiguity note rather than inventing a tag name.
2. **Field Identification (`FR-17`):**
   - Matches normalized key-value labels and engineering patterns across pump type, flow rate, head, pressure (suction/discharge/design/test), motor power/electrical specs, materials (casing/impeller/shaft/seal), operating conditions (fluid, temperature, viscosity, SG, solids, NPSHa), and additional parameters (RPM, flanges, standards).
3. **Value Normalization & Unit Handling (`FR-15`, `OQ-08`):**
   - Captures `originalValue` (e.g., `"500 GPM"`), `normalizedValue` (cleaned string/numeric representation), and `unit` (`"GPM"` or standardized `"m³/h"` only if conversion confirmed).
4. **Missing & Conflicting Values (`FR-19`, `WF-06`, `WF-07`):**
   - Unstated fields or placeholders (`"TBD"`, `"N/A"`, `"-"`, `"By Vendor"`) are marked `MISSING` or `AMBIGUOUS`—**never fabricated**.
   - If two locations specify different values for the same field on the same pump (e.g., Page 3 vs. Page 18 addendum), both values and their `SourceReference`s are preserved and flagged `CONFLICTING` with an `ExtractionWarning`.

### 3.2 `BiddingConditionExtractor`
1. **Clause & Section Scanning (`FR-20`):**
   - Scans normalized text/table rows using curated domain keyword/clause classifiers across: eligibility requirements, financial criteria (turnover, EMD, PBG), previous experience, certifications (`ISO`, `API`, `ATEX`, `CE`), submission deadlines & validity, technical qualifications (witness tests, warranty), mandatory documentation, and other commercial terms.
2. **Provenance & Traceability (`FR-21`):**
   - Every extracted condition encapsulates the matched clause/summary plus its exact `SourceReference` (`documentName`, `pageNumber` or `sheetName`/`rowIndex`/`cellRef`).
3. **No Fabrication:**
   - Absent categories yield empty collections rather than synthetic assumptions.

---

## 4. Data Architecture (`model` & `dto` — Provisional)

> [!CAUTION]
> Internal domain models (`model`) are decoupled from public API `dto` classes so that when Challenge 2 locks the exact JSON schema (`OQ-02`), only `dto` and `OutputMappingService` need schema alignment.

### 4.1 Internal Domain Models (`model`)
- **`SourceReference`:** `documentName`, `pageNumber` (nullable), `sheetName` (nullable), `rowIndex` (nullable), `cellReference` (nullable), `locationSummary`.
- **`ExtractedValue`:** `originalValue`, `normalizedValue`, `unit`, `extractionStatus` (`EXTRACTED`, `MISSING`, `AMBIGUOUS`, `CONFLICTING`), `sourceReference`, `alternativeValues` (for conflicts), `confidenceNote` *(optional)*.
- **`PumpSpecification`:** `pumpIdentifier`, `pumpType`, `flowRate`, `head`, `pressure`, `motorPower`, `materialSpecifications` (map/list of component → `ExtractedValue`), `operatingConditions` (fluid, temperature, viscosity, specificGravity, npsha, etc.), `additionalParameters`, `sourceReferences`.
- **`BiddingCondition`:** `category` (provisional enum aligned with `FR-20`), `description`, `extractedValueOrDetail`, `isMandatory` *(if stated)*, `sourceReference`.
- **`ExtractionWarning`:** `code`, `message`, `sourceReference`.
- **`TenderExtractionResult`:** `documentName`, `detectedFormat`, `extractionStatus` (`SUCCESS`, `PARTIAL_SUCCESS`, `EMPTY_MATCH`), `pumps` (`List<PumpSpecification>`), `biddingConditions` (`List<BiddingCondition>`), `warnings` (`List<ExtractionWarning>`).

### 4.2 Public API DTOs (`dto` — Provisional)
- **`TenderAnalysisResponse` *(provisional)*:** Public JSON projection of `TenderExtractionResult` annotated with `@Valid` / `@NotNull` constraints per confirmed Challenge 2 schema.
- **`ErrorResponseDto` *(provisional)*:** `timestamp`, `status`, `errorCode`, `message`, `path` (never exposes stack traces or document contents).
- **`HealthResponseDto`:** `status` (`UP`), `service`, `ocrAvailable` *(optional diagnostic)*.
