# Input and Output Specification: Tender Intelligence System (TIS)

**Document Status:** Phase 1 Baseline — Official Output JSON Schema & Additional Formats Require Confirmation  
**Last Updated:** 2026-12-06  
**Source of Truth:** Official Analyzer Technologies Challenge 2 Specification *(Not yet present in repository)*

> [!CAUTION]
> **No Fabricated Schema:** Per project rules, the exact official JSON field names, nesting hierarchy, data types, and null/missing conventions are **NOT invented** here. This document defines the **conceptual data elements and document complexities** derived from the business domain, and explicitly marks schema-level items as **`[CONFIRMATION REQUIRED]`**.

---

## 1. Input Specification

### 1.1 Supported Input Document Formats

| Format | Extensions | Detection Signature | Processing Engine | Confirmation Status |
|---|---|---|---|---|
| **Text-based PDF** | `.pdf` | `%PDF-` header + selectable text | Apache PDFBox | Confirmed (Baseline) |
| **Excel OpenXML** | `.xlsx` | ZIP/OOXML (`PK`) container | Apache POI (`XSSF`) | Confirmed (Baseline) |
| **Excel Legacy Binary** | `.xls` | OLE2 (`D0 CF 11 E0`) header | Apache POI (`HSSF`) | Confirmed (Baseline) |
| **Scanned / Image-based PDF** | `.pdf` | `%PDF-` header + low/no text layer | PDFBox Render + Tesseract OCR | Confirmed (Baseline) |
| **Standalone Images** | `.png`, `.jpg`, `.jpeg`, `.tiff` | Image magic bytes | Tesseract OCR | `[CONFIRMATION REQUIRED]` |
| **Word / Text / Archives** | `.docx`, `.csv`, `.txt`, `.zip` | Container/text check | TBD if mandated | `[CONFIRMATION REQUIRED]` |

### 1.2 Document Complexity Characteristics

Real-world pump tender packages exhibit high structural variability that Phase 2–8 design must accommodate:

1. **Multiple Pages (PDF & Scanned PDF):**
   - Tenders frequently span 10–100+ pages, with technical pump datasheets separated from commercial/legal bidding clauses across distant sections.
   - Mixed-mode PDFs may combine native vector text pages with scanned vendor datasheets or signed addenda.
   - Headers, footers, page numbers, and watermarks repeat across pages and must not pollute extracted parameter values.
2. **Multiple Sheets (Excel):**
   - Workbooks often separate equipment schedules, technical questionnaires, spare parts, and commercial compliance checklists across multiple tabs.
   - Spreadsheets may include hidden sheets, blank separator rows, multi-row headers, merged cells, and Excel formulas (e.g., unit conversions or totals) where evaluated display values are needed.
3. **Tables and Structured Content:**
   - Pump specifications appear in varied layouts: vertical datasheet key-value forms, horizontal multi-pump comparison matrices (one column per pump tag), and nested BOQ tables.
   - Bidding conditions appear as numbered clauses, bulleted checklists, or compliance matrices (`Mandatory / Optional`, `Pass / Fail`).
4. **Scanned Documents & OCR Challenges:**
   - Low-DPI scans, skewed pages, stamps/signatures overlapping text, and table gridlines can cause character confusion (e.g., `0` vs `O`, `1` vs `l`, `m³` vs `m3`).
   - OCR output requires careful normalization without distorting numerical digits.
5. **Missing or Ambiguous Information:**
   - Tender documents frequently leave optional or vendor-proposed fields blank (`TBD`, `By Vendor`, `N/A`, `-`), state ranges (`100–120 m³/h`), or use inconsistent engineering units (`GPM` vs `m³/h`, `ft` vs `m`, `HP` vs `kW`, `PSI` vs `bar`).
   - Ambiguous or absent values must be preserved honestly as missing/ambiguous rather than guessed.

---

## 2. Expected Output Specification (Conceptual — Schema Confirmation Pending)

> [!IMPORTANT]
> **Exact JSON Schema:** `[CONFIRMATION REQUIRED]` — To be locked directly against the official **Analyzer Technologies Challenge 2** specification once provided.

### 2.1 Required Information Domain A: Document & Processing Metadata
*(Exact field names & structure: `[CONFIRMATION REQUIRED]`)*
- Sanitized source document filename / identifier
- Detected document format / processing method (e.g., PDF text, Excel, OCR)
- Processing timestamp / status *(if included in schema)*
- Extraction warnings (e.g., partial OCR failure, missing sections — *proposed enhancement / subject to schema*)

### 2.2 Required Information Domain B: Pump-Specific Technical Requirements
Must support **one or multiple pumps** per tender document. For each identified pump item, capture available parameters and provenance:

| Conceptual Parameter | Examples in Pump Tenders | Notes / Ambiguity Handling |
|---|---|---|
| **Pump Identifier / Tag** | `P-101A/B`, `Item 1`, `Cooling Water Pump` | Distinguishes multiple pumps in one document |
| **Pump Type** | Centrifugal, Submersible, Multistage, Positive Displacement, Slurry, API 610 | Capture standard/classification if stated |
| **Flow Rate (Capacity)** | `150 m³/h`, `500 GPM`, `40–60 L/s` | Preserve raw value + unit (and normalized form if required) |
| **Head (TDH)** | `45 m`, `120 ft` | Distinguish rated/shutoff head if stated |
| **Pressure** | Design pressure `16 bar`, Suction/Discharge pressure `10 bar`, `150 PSI` | Keep pressure context (suction/discharge/design/test) |
| **Motor Power / Drive** | `37 kW`, `50 HP`, `400V / 50Hz / 3-Phase`, `IE3` | Distinguish absorbed vs. rated motor power if present |
| **Material Specifications** | Casing `SS316` / `CF8M`, Impeller `Bronze`, Shaft `SS410`, Mechanical Seal `SiC/SiC` | Capture component-to-material mapping where stated |
| **Operating Conditions** | Fluid/medium, temperature (`85 °C`), viscosity, specific gravity, solids %, pH, NPSHa, ambient/site conditions | Preserve ranges and fluid properties |
| **Other Technical Parameters** | Speed (`RPM`), flange rating (`ANSI 150#` / `PN16`), efficiency, noise limits, accessories, testing/inspection standards | Extensible capture for tender-specific engineering parameters |
| **Source Reference** | File name, page number(s), or sheet/row/cell reference | Required for Sales Engineer verification |

### 2.3 Required Information Domain C: Bidding Conditions
Must capture commercial, legal, and qualification conditions present in the tender alongside source provenance:

| Conceptual Category | Examples in Tender Documents |
|---|---|
| **Eligibility Requirements** | OEM-only participation, local registration, joint-venture rules, non-blacklisting declarations |
| **Financial Criteria** | Minimum annual turnover, net worth, bid security / EMD amount, performance bank guarantee (`%`) |
| **Previous Experience** | Minimum years in operation, number of similar pumps supplied/commissioned in past N years, reference certificates |
| **Certifications & Standards** | `ISO 9001`, `ISO 14001`, `API 610`, `ATEX`, `CE`, `UL/FM`, factory test certifications |
| **Submission Deadlines & Schedule** | Clarifications cutoff, bid submission date/time/timezone, bid validity period, delivery schedule |
| **Technical Qualifications** | Compliance with datasheet tolerances, witness testing requirements, warranty period, spare parts commitment |
| **Mandatory Documentation** | Signed technical compliance sheet, GA drawings, performance curves, tax/registration certificates, OEM authorization |
| **Other Bidding Conditions** | Payment terms, Incoterms, liquidated damages, penalty clauses |
| **Source Reference** | File name, page number(s), or sheet/row/cell reference per condition |

---

## 3. Rules for Missing, Ambiguous, and Conflicting Data

1. **No Fabrication:** If a parameter or bidding condition is absent from the document, it must remain explicitly unset/`null`/empty per the confirmed schema—never defaulted to `0`, `"None"`, or guessed values.
2. **Preserve Raw Value + Provenance:** When units vary (`GPM` vs `m³/h`) or ranges appear (`100–120`), never discard the original text/numeric precision.
3. **Conflicts Across Sections:** If two pages state conflicting values (e.g., addendum vs. base tender), capture/surface the ambiguity or preserve both with source references *(exact conflict resolution rule: `[CONFIRMATION REQUIRED]`)*.

---

## 4. Items Requiring Official Challenge 2 Confirmation

1. Exact top-level and nested **JSON schema** (field names, camelCase vs. snake_case, types, required vs. nullable fields).
2. Exact representation of **units** (combined string `"150 m3/h"` vs. structured `{ "value": 150, "unit": "m3/h" }`).
3. Whether **single-file** or **multi-file bundle** upload is required per API call.
4. Whether **standalone image files** or **`.docx`/`.csv`** are required input formats.
5. Exact **HTTP endpoint contract** and **error response JSON schema**.
