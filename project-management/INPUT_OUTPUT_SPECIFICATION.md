# Input and Output Specification: Tender Intelligence System (TIS)

**Document Status:** Complete with Documented Assumptions — Official Output JSON Schema & Additional Formats Require Confirmation  
**Last Updated:** 2026-12-06  
**Source of Truth:** Official Analyzer Technologies Challenge 2 Specification *(Not present in repository)*

> [!CAUTION]
> **No Fabricated Schema:** Official Challenge 2 JSON field names, exact nesting hierarchy, and error payload keys are **NOT invented**. Sections 2.2–2.4 define a **provisional conceptual data model** strictly labeled pending confirmation (`OQ-02`). **Principle:** The application must never fabricate missing tender information.

---

## 1. Input Specification

### 1.1 Supported Baseline vs. Proposed Additional Formats

| Format | Extensions | Detection / Magic Signature | Extraction Strategy | Status |
|---|---|---|---|---|
| **Text-based PDF** | `.pdf` | `%PDF-` header + selectable text density | Apache PDFBox text extraction | `CONFIRMED_BASELINE` |
| **Excel OpenXML** | `.xlsx` | ZIP/OOXML (`PK`) container + workbook entries | Apache POI (`XSSFWorkbook`) | `CONFIRMED_BASELINE` |
| **Excel Legacy Binary** | `.xls` | OLE2 (`D0 CF 11 E0 A1 B1 1A E1`) header | Apache POI (`HSSFWorkbook`) | `CONFIRMED_BASELINE` |
| **Scanned / Image PDF** | `.pdf` | `%PDF-` header + low/zero selectable text | PDFBox page render + Tesseract OCR | `CONFIRMED_BASELINE` |
| **Standalone Images** | `.png`, `.jpg`, `.jpeg`, `.tiff` | Image magic bytes | Direct Tesseract OCR | `PROPOSED / NEEDS CONFIRMATION (OQ-03)` |
| **Word / CSV / Text / Zip** | `.docx`, `.csv`, `.txt`, `.zip` | Container/MIME inspection | POI `XWPF` / CSV parser if mandated | `PROPOSED / NEEDS CONFIRMATION (OQ-03)` |

### 1.2 File Validation Rules
1. **Presence & Non-Empty:** File must be present in the multipart payload and have `size > 0` bytes (`FR-05`).
2. **Configurable Size & Page Limits:** Maximum upload size (MB) and maximum PDF page/OCR page counts must be **externalized configuration properties** (e.g., `tis.upload.max-file-size`, `tis.ocr.max-pages`) rather than hardcoded, until official limits are confirmed (`OQ-07`).
3. **Format & Signature Match:** File extension must be in the allowed set AND match actual file header/magic bytes (`FR-03`) to block spoofed files.
4. **Filename Sanitization:** Strip directory paths (`../`, `\`, drive prefixes) from client filenames; never use client filenames on disk—store temporarily using UUID filenames in an isolated directory (`FR-02`, `FR-06`).
5. **Passive Read-Only Parsing:** Macros, embedded scripts, and external hyperlinks inside Excel/PDF files must never be executed (`NFR-05`).

### 1.3 Document Complexity & Extraction Strategies

#### A. Text Extraction Strategy (`PDF` & `Excel`)
- **PDF (Apache PDFBox):** Inspect character count per page. Native text pages extract ordered text blocks tagged with `pageNumber` (`1..N`). Layout-preserving extraction (`FR-08`) groups tabular columns cleanly where feasible.
- **Excel (Apache POI):** Iterate visible sheets (`sheetName`), rows (`rowIndex`), and cells (`cellRef`). Use `DataFormatter` / `FormulaEvaluator` safely to read cached/evaluated cell values without executing macros. Skip completely blank rows/sheets cleanly; optionally propagate merged headers (`FR-10`).

#### B. OCR Processing Strategy (`Scanned PDFs`)
- **Mixed PDF Support:** Evaluate text density page-by-page (`FR-04`). Only pages below a configurable text threshold trigger OCR so native pages retain 100% digital text fidelity.
- **Rendering & Tesseract Execution:** Render scanned PDF pages via PDFBox at configurable DPI (e.g., externalized `tis.ocr.dpi`), execute Tesseract OCR (`eng` baseline per `ASM-01`), and tag output with `pageNumber`.
- **Resource Control:** Clean up rendered page image buffers and temporary files deterministically in `finally` blocks (`FR-02`).

#### C. Document Complexity Challenges
- **Multi-Page & Multi-Sheet Tenders:** Pump specifications and commercial terms often span distant sections or separate workbook tabs. Provenance must travel with every extracted block.
- **Tables & Structured Content:** Datasheets appear as vertical key-value forms, horizontal multi-pump matrices, or BOQ schedules; bidding clauses appear as numbered legal paragraphs or compliance matrices.
- **Scanned Artifacts:** Skew, stamps, gridlines, and low DPI can cause character confusion (`O`/`0`, `l`/`1`, `m3`/`m³`). Normalization must clean spacing/symbols without altering numeric digits (`FR-14`, `FR-15`).

---

## 2. Output Specification (Provisional Conceptual Model — Official Schema Pending `OQ-02`)

> [!IMPORTANT]
> **Official Output Format:** JSON (`application/json`, UTF-8) serialized via Jackson (`FR-25`). Exact top-level keys, field names, nesting, and null/empty conventions require official Challenge 2 confirmation (`OQ-02`).

### 2.1 Value-Level Representation Principle (Conceptual)
To enforce **"never fabricate missing tender information"** and preserve engineering auditability, extracted values should conceptually retain:
- `originalValue`: Raw text/number exactly as found in the tender (e.g., `"150 GPM"`, `"100-120"`, `"SS316L"`).
- `normalizedValue`: Cleaned/standardized value where applicable (preserving exact numeric precision).
- `unit`: Standardized or original unit string (e.g., `"m3/h"`, `"bar"`, `"kW"`, `"°C"`).
- `sourceDocument`: Sanitized logical filename of the uploaded tender.
- `locationReference`: Traceable location (`pageNumber` for PDF/OCR; `sheetName`, `rowIndex`, `cellReference` for Excel).
- `extractionStatus`: e.g., `EXTRACTED`, `MISSING`, `AMBIGUOUS`, `CONFLICTING`.
- `confidence` / `ambiguityNote` *(optional / if supported by final implementation and schema)*.

### 2.2 Provisional Conceptual Model: Document & Processing Metadata
*(Subject to official Challenge 2 schema)*
- `documentName` (sanitized filename)
- `detectedFormat` (e.g., `PDF_TEXT`, `PDF_SCANNED`, `PDF_MIXED`, `XLSX`, `XLS`)
- `processingStatus` (e.g., `SUCCESS`, `PARTIAL_SUCCESS`, `FAILED` — proposed `FR-28`)
- `warnings` (list of non-fatal extraction/OCR/conflict notices — proposed `FR-24`)

### 2.3 Provisional Conceptual Model: Pump Requirement Data Model
Supports `0..N` pump entries per tender (`FR-18`):

| Conceptual Field | Description | Examples | Missing / Ambiguous Rule |
|---|---|---|---|
| `pumpIdentifier` | Tag, item number, or pump label | `P-101A/B`, `Item 1` | Generated sequential label only if unnamed, flagged as derived; never fabricate tag |
| `pumpType` | Pump classification / standard | `Centrifugal`, `API 610`, `Submersible` | `null` / `MISSING` if unstated |
| `flowRate` | Rated/design/range flow capacity | `150 m³/h`, `500 GPM` | Preserve raw + unit; flag if conflicting |
| `head` | Total dynamic head (TDH) | `45 m`, `120 ft` | `null` / `MISSING` if unstated |
| `pressure` | Design, suction, discharge, or test pressure | `16 bar`, `150 PSI` | Retain pressure type context if present |
| `motorPower` | Rated/absorbed motor power & electrical specs | `37 kW`, `50 HP`, `400V/50Hz` | `null` / `MISSING` if unstated |
| `materialSpecifications` | Casing, impeller, shaft, seal materials | `CF8M / SS316`, `Bronze`, `SiC/SiC` | Capture component-material pairs where stated |
| `operatingConditions` | Fluid, temperature, viscosity, SG, solids, NPSHa | `Water`, `85 °C`, `SG 1.05` | Preserve ranges (`15–85 °C`) without collapsing |
| `additionalParameters` | Speed (`RPM`), flange rating, efficiency, testing, etc. | `2900 RPM`, `PN16`, `API 610 witness test` | Extensible key-value map/list |
| `sourceReference` | Document name + page or sheet/row/cell | `tender.pdf (Page 4)` / `Schedule (Row 12)` | Mandatory provenance for extracted item |

### 2.4 Provisional Conceptual Model: Bidding Condition Data Model
Supports `0..N` bidding condition items grouped or tagged by category (`FR-20`, `FR-21`):

| Conceptual Category | Description | Examples |
|---|---|---|
| `eligibilityRequirements` | Bidder qualification & legal standing rules | OEM-only, local registration, JV eligibility |
| `financialCriteria` | Turnover, net worth, EMD/bid bond, PBG | Min annual turnover, 2% EMD, 10% PBG |
| `previousExperience` | Past supply/commissioning track record | 5 similar pumps supplied in last 3 years |
| `certifications` | Mandatory quality/product/safety standards | `ISO 9001`, `ATEX`, `API 610`, `CE` |
| `submissionDeadlines` | Clarifications, bid due date/time/timezone, validity | `2026-12-20 14:00 UTC`, 90-day bid validity |
| `technicalQualifications` | Compliance tolerances, testing, warranty, spares | 24-month warranty, witness performance test |
| `mandatoryDocumentation` | Required bid attachments & declarations | Signed datasheet, GA drawing, tax cert, OEM auth |
| `otherConditions` | Payment terms, Incoterms, LD/penalty clauses | `CIF`, Net 30, 0.5%/week LD |
| `sourceReference` | Document name + page or sheet/row/cell | `tender.pdf (Page 22)` |

---

### 2.5 Provisional Unified JSON Contract (Phase 9 — Internal Only Pending `OQ-02`)
Implemented via `TenderExtractionResponse` (`schemaVersion: "provisional-1.0"`) in `StructuredJsonGenerationService`:
- `schemaVersion`: Provisional schema identifier (`"provisional-1.0"`). Not an official Challenge 2 contract (`TIS-002B` remains `BLOCKED`).
- `document` (`DocumentMetadata`): `fileName`, `format`, `parsingStatus`, `processedAt` (ISO-8601 `Instant`).
- `extractionSummary` (`ExtractionSummary`): `pumpCount`, `biddingConditionCount`, `unresolvedParameterCount`, `unresolvedConditionCount`, `totalUnresolvedCount`, `conflictCount`, `warningCount`.
- `pumpRequirements`: Preserves Phase 7 `PumpRequirement` list (`[]` when none).
- `biddingConditions` & `biddingConditionsByCategory` & `missingBiddingCategories`: Preserves Phase 8 conditions, category grouping, and unfabricated missing category markers.
- `unresolvedItems` (`List<UnresolvedItem>`): Combines unresolved Phase 7 parameters (`PUMP_PARAMETER`) and Phase 8 obligations (`BIDDING_CONDITION`) without flattening domain category, item type, raw text/value, unit, status, or `SourceLocation`.
- `warnings` (`List<ExtractionWarning>`): Deduplicates shared upstream pipeline warnings into `DOCUMENT_PIPELINE` while retaining domain-specific warnings tagged `PUMP_EXTRACTION` / `BIDDING_EXTRACTION`.

---

## 3. Rules for Missing, Ambiguous, and Conflicting Values

1. **Missing Values:** Absent fields must be represented explicitly as `null` / empty / `MISSING` per confirmed schema—never guessed or defaulted to `0` (`ADR-007`).
2. **Ambiguous Values:** Values marked `"TBD"`, `"By Vendor"`, `"As per site"`, or illegible OCR tokens are recorded with `AMBIGUOUS` status/note and raw text rather than coerced into numbers.
3. **Conflicting Values:** Contradictory values across pages/sheets (e.g., addendum vs. base spec) retain **all conflicting candidates with their respective source references** and surface a conflict indicator (`WF-07`).

---

## 4. Schema Items Requiring Official Confirmation (`OQ-02`, `OQ-03`, `OQ-08`)

1. Exact JSON root object, field names (`camelCase` vs. `snake_case`), and nesting structure.
2. Exact representation of value + unit (`String` vs. structured value-unit-provenance object).
3. Exact enum/marker for missing values (`null` vs. omitted vs. `"MISSING"`).
4. Whether unit conversion (e.g., `GPM` → `m³/h`) is required alongside raw values.
5. Whether standalone images, `.docx`, or `.csv` are required input formats.
