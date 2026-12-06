# Data Flow: Tender Intelligence System (TIS)

**Status:** Phase 2 Provisional Data Flow — Final Output DTO Mapping Pending `OQ-02`  
**Last Updated:** 2026-12-06

---

## 1. End-to-End Request Sequence

```mermaid
sequenceDiagram
    autonumber
    actor Client as Sales Engineer / Client
    participant Ctrl as DocumentParsingController
    participant Svc as DocumentParsingService
    participant Val as FileValidationService
    participant Temp as Isolated Temp Storage
    participant Router as DocumentParserFactory (PDFBox / POI / OCR)
    participant Norm as TextNormalizer
    participant Pump as PumpRequirementExtractor
    participant Bid as BiddingConditionExtractor

    Client->>Ctrl: POST multipart tender file (provisional)
    Ctrl->>Svc: processTender(MultipartFile)
    Svc->>Val: validateUpload(file)
    Val-->>Svc: Validated DocumentFormat + sanitized name
    Svc->>Temp: storeIsolatedTempFile(file)
    Temp-->>Svc: Path (UUID temp file)
    Svc->>Router: parse(tempFile, format, sanitizedName)
    Router-->>Svc: ParsedDocument (segments + SourceReference)
    Svc->>Norm: normalize(parsedDocument)
    Norm-->>Svc: NormalizedDocument (raw + normalized + units)
    Svc->>Pump: extract(normalizedDocument)
    Pump-->>Svc: List of PumpSpecification (with provenance)
    Svc->>Bid: extract(normalizedDocument)
    Bid-->>Svc: List of BiddingCondition (with provenance)
    Svc->>Val: validateOutput(responseDto)
    Val-->>Svc: Validated TenderAnalysisResponse
    Svc->>Temp: deleteTempFile(tempPath) in finally
    Svc-->>Ctrl: TenderAnalysisResponse
    Ctrl-->>Client: HTTP 200 OK (application/json)
```

---

## 2. Data Transformation Stages

| Stage | Input Data | Transformation | Output Data | Provenance Preserved |
|---|---|---|---|---|
| **1. Boundary Validation** | `MultipartFile` | Check presence, `size > 0`, `size <= max`, extension + magic bytes, sanitize name | `ValidatedUpload` | `sanitizedFilename` |
| **2. Isolated Storage** | Stream bytes | Write to `<tempDir>/<uuid>.<ext>` | `Path tempFile` | Logical filename carried separately |
| **3. Document Parsing *(Implemented Phase 5)*** | `tempFile` + `DocumentFormat` | PDFBox (`PdfDocumentParser` with `OcrService` fallback per low-text page) or POI (`ExcelDocumentParser` for `.xlsx`/`.xls`) | `ParsedDocument` (`List<ParsedTextBlock>`) | `pageNumber` (PDF/OCR) or `sheetName`, `rowNumber`, `columnNumber`, `cellReference` (Excel) |
| **4. Normalization** | `ParsedDocument` | Clean whitespace/encoding, standardize unit labels without altering raw digits | `NormalizedDocument` | Segment-level `SourceReference` preserved 1:1 |
| **5. Parallel-Independent Extraction** | `NormalizedDocument` | `PumpRequirementExtractor` groups per pump; `BiddingConditionExtractor` categorizes clauses; detects missing & conflicting values | `TenderExtractionResult` | Every `ExtractedValue` & `BiddingCondition` holds `SourceReference` |
| **6. Mapping & Output Validation** | `TenderExtractionResult` | Map `model` → provisional `dto`; run Jakarta `Validator` | Validated `TenderAnalysisResponse` | Provenance projected per Challenge 2 schema (`OQ-02`) |
| **7. Serialization & Cleanup** | Validated DTO | Jackson serializes UTF-8 JSON; `finally` deletes `tempFile` | HTTP `200 OK` JSON | Zero temp files retained on disk |

---

## 3. Provenance, Missing & Conflicting Data Flow

- **Immutable Provenance:** Parsers create `SourceReference` objects at read time; normalizers and extractors pass them through without re-indexing.
- **Zero Fabrication:** When a pump parameter or bidding condition is absent, the extractor records `ExtractionStatus.MISSING` (or leaves the field `null`/empty per schema) instead of inventing defaults.
- **Conflict Retention:** When multiple locations report different values for the same pump field, `ExtractedValue` retains `ExtractionStatus.CONFLICTING`, all candidate values with their respective `SourceReference`s, and appends an `ExtractionWarning`.
