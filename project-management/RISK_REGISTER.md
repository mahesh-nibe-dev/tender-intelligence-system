# Risk Register: Tender Intelligence System (TIS)

**Last Updated:** 2026-12-06

---

## 1. Technical Risks

| Risk ID | Description | Probability | Impact | Mitigation | Status |
|---|---|---|---|---|---|
| **RSK-T01** | **Poor quality scanned documents:** Low DPI, skew, stamps, or handwritten marks degrade readability. | Medium | High | Use configurable DPI rendering in PDFBox, optional grayscale/contrast preprocessing (`FR-13`), and surface partial/low-quality warnings (`FR-24`) instead of failing silently. | Open |
| **RSK-T02** | **OCR inaccuracies:** Tesseract misreads engineering symbols/digits (e.g., `0`/`O`, `1`/`l`, `m³`). | High | High | Preserve raw OCR text alongside normalized values, avoid blind numeric corrections without context, and validate against representative scan fixtures in Phase 05/11. | Open |
| **RSK-T03** | **Complex tender tables:** Multi-column PDF datasheets, nested BOQs, and merged Excel cells lose row/column alignment. | High | High | Use row/cell coordinate tracking in POI (`FR-09`), merged-cell propagation (`FR-10`), and layout-aware PDF text ordering (`FR-08`) in Phase 05. | Open |
| **RSK-T04** | **Multiple pumps in one tender:** Parameters from Pump A leak into Pump B or fail to group accurately. | High | High | Design explicit pump-boundary detection (tags, item headers, table columns/rows) and isolate per-pump parameter contexts (`FR-18`, `WF-05`). | Open |
| **RSK-T05** | **Inconsistent units:** Tenders mix `m³/h`, `GPM`, `L/s`, `bar`, `PSI`, `kW`, `HP` across pages/sheets. | High | Medium | Standardize unit notation labels safely while preserving exact original numeric values and unit strings (`FR-15`, `ADR-007`). | Open |
| **RSK-T06** | **Missing technical values:** Tenders omit motor power, NPSH, materials, or financial thresholds (`TBD`/`N/A`/blank). | High | Medium | Enforce zero-fabrication rule (`FR-19`): represent missing fields explicitly as `null`/unset/`MISSING` per final schema. | Open |
| **RSK-T07** | **Conflicting values:** Addenda or separate sheets state contradictory duty points or deadlines. | Medium | High | Detect multiple distinct candidate values across locations and retain all candidates with source provenance (`WF-07`). | Open |
| **RSK-T08** | **Unsupported or spoofed document formats:** Users upload `.docx`, archives, or renamed non-PDF/non-Excel files; `.xls` magic bytes (`D0 CF 11 E0`) are shared across legacy OLE2 formats. | Medium | Medium | Phase 4 enforces extension allow-list, PDF/OLE2 magic bytes, OOXML `xl/workbook.xml` container verification, and MIME consistency (`415`/`400`). Full `.xls` BIFF workbook check remains open until Phase 05 Apache POI (`ADR-016`). | Open |
| **RSK-T09** | **Large documents:** 100+ page PDFs or huge Excel files cause JVM memory exhaustion (OOM) or timeouts. | Medium | High | Phase 4 enforces configurable `10MB` provisional `spring.servlet.multipart` and `tis.upload.max-file-size-bytes` bounds (`413`). Phase 05+ streaming/page limits remain pending `OQ-07`. | Open |
| **RSK-T10** | **Dependency and native OCR installation issues:** Tesseract binary or `tessdata` is missing on the current development machine and may vary across Windows/Linux environments. | High | High | Phase 5 implemented `OcrService` / `TesseractCliOcrService` with explicit `503 OCR_ENGINE_UNAVAILABLE` / `PARTIAL_SUCCESS` warnings and mocked OCR unit tests; live Tesseract execution remains unverified until Tesseract is installed (`TIS-008`). | **ACTIVE** |
| **RSK-T11** | **Incorrect extraction:** Regex/rule heuristics miss phrasing variants or extract false positives. | High | High | Build comprehensive unit tests covering phrasing variations, negative fixtures, and empty tenders in Phases 07–11; surface warnings where uncertain. | Open |
| **RSK-T12** | **Incorrect source references:** Off-by-one page/row indices or lost provenance during normalization. | Medium | High | Carry immutable provenance metadata (`document`, `page`/`sheet`/`row`) from parser outputs directly through normalizer and extractors (`FR-21`). | Open |
| **RSK-T13** | **Tesseract Java integration friction:** Native JNI (Tess4J) library loading vs. `ProcessBuilder` CLI path differences across Windows/Linux hosts. | Medium | Medium | Isolate OCR behind `OcrEngine` interface (`ADR-012`), externalize binary/`tessdata` paths via config, and validate on target host in Phase 05. | Open |
| **RSK-T14** | **Synchronous timeout on large scanned PDFs:** Running OCR on high-page-count scanned tenders within a single HTTP request may exceed client/server timeouts. | Medium | High | Enforce configurable page/size bounds (`OQ-07`), process/dispose rendered page images sequentially, and document timeout/async trade-off if large scans are required. | Open |

---

## 2. Business & Project Risks

| Risk ID | Description | Probability | Impact | Mitigation | Status |
|---|---|---|---|---|---|
| **RSK-B01** | **Unconfirmed output schema & official spec (`OQ-01`, `OQ-02`):** Official Challenge 2 specification is absent from the workspace, preventing schema and API contract freeze. | High | High | Separate baseline Phase 1 analysis (`TIS-002A`) from official spec reconciliation (`TIS-002B`), use a provisional conceptual model, and do not freeze contracts or start Phase 03 until confirmed. | **ACTIVE** |
| **RSK-B02** | **Time constraints:** Challenge deadline pressure combined with OCR + multi-format extraction complexity threatens full scope delivery. | Medium | High | Enforce strict `P0` MVP prioritization (`REQUIREMENTS.md` Section 6.1), defer UI/DB/async queues (`ADR-006`), and deliver incrementally phase-by-phase. | Open |
| **RSK-B03** | **Loss of Sales Engineer trust:** Fabricated default values or misattributed pump specs/deadlines could lead to incorrect quotes or bid disqualification. | Medium | High | Never fabricate missing data (`FR-19`), preserve original values + provenance (`NFR-08`), and prioritize deadline/certification accuracy (`FR-20`, `FR-21`). | Open |
