# Risk Register: Tender Intelligence System (TIS)

**Last Updated:** 2026-12-06

---

## 1. Technical Risks

| Risk ID | Risk Description | Likelihood | Impact | Mitigation Strategy | Status |
|---|---|---|---|---|---|
| **RSK-002** | Scanned PDFs have poor DPI, skew, stamps, or complex tables causing low OCR accuracy | Medium | High | Plan configurable DPI rendering and optional image preprocessing (grayscale/contrast) in Phase 05; validate against representative scan fixtures | Open |
| **RSK-003** | Tender documents contain multi-pump tables, horizontal matrices, or scattered specs across pages/sheets | High | High | Preserve page/sheet/row provenance from Phase 05 onward; design explicit pump-boundary and parameter-association rules in Phase 07 | Open |
| **RSK-004** | Tesseract native binary/`tessdata` dependency varies across developer and evaluation environments | Medium | Medium | Externalize Tesseract path and `tessdata` directory via Spring configuration properties; document OS setup clearly; consider Docker only if justified | Open |
| **RSK-005** | Large, malformed, encrypted, or malicious uploaded files cause memory exhaustion (OOM) or security issues | Medium | High | Enforce upload size bounds, magic-byte/MIME validation, path traversal sanitization, bounded parsing, non-execution of macros, and `finally` temp cleanup in Phase 04 | Open |
| **RSK-006** | Unit conversions or text normalization alter original tender numerical values or introduce rounding errors | Medium | High | Preserve raw numeric values and original unit strings alongside any standardized representations; enforce strict numeric integrity tests in Phase 06 | Open |
| **RSK-007** | Mixed PDFs (native text pages + embedded scanned pages) lose content if routed strictly at file level | Medium | High | Inspect extractable text density page-by-page in Phase 05 and apply OCR fallback per scanned page | Open |

---

## 2. Business & Project Risks

| Risk ID | Risk Description | Likelihood | Impact | Mitigation Strategy | Status |
|---|---|---|---|---|---|
| **RSK-001** | Official Analyzer Technologies Challenge 2 specification is unavailable or delayed, blocking final schema and API contracts | High | High | Separate baseline Phase 1 analysis (`TIS-002A`) from official spec confirmation (`TIS-002B`); block Phase 02 finalization and Phase 03 code until spec is confirmed | **ACTIVE** |
| **RSK-008** | Sales Engineers lose trust if missing or ambiguous pump specs/bid conditions are silently defaulted or misattributed | Medium | High | Enforce zero-fabrication policy (`ADR-007`), explicit missing-value representation, and mandatory source page/sheet provenance on extracted items | Open |
| **RSK-009** | Misclassification or omission of critical bidding conditions (e.g., deadlines, mandatory certifications, EMD) causes bid disqualification | Medium | High | Treat bidding condition extraction (`FR-20`, `FR-21`) as high-priority with dedicated negative/edge-case tests in Phase 08 & 11 | Open |
| **RSK-010** | Scope creep (web UI, database persistence, external integrations) delays MVP delivery within challenge timeline | Medium | Medium | Enforce strict MVP vs. Post-MVP boundary (`REQUIREMENTS.md` Section 2, `ADR-006`) unless explicitly mandated by Challenge 2 brief | Open |
