# Risk Register: Tender Intelligence System (TIS)

**Last Updated:** 2026-12-06

| Risk ID | Risk Description | Category | Likelihood | Impact | Mitigation Strategy | Status |
|---|---|---|---|---|---|---|
| RSK-001 | Official Analyzer Technologies Challenge 2 specification is unavailable or delayed | Requirements | High | High | Block `TIS-002` and `API_DESIGN.md` finalization until official brief is supplied; do not invent schemas or requirements | **ACTIVE** |
| RSK-002 | Scanned PDFs have poor DPI, skew, or complex tables causing low OCR accuracy | Technical | Medium | High | Plan image preprocessing (DPI scaling, grayscale/thresholding) in Phase 05 and validate against real/representative scans | Open |
| RSK-003 | Tender documents contain multi-pump tables or scattered specs across pages/sheets | Domain/NLP | High | High | Preserve page/sheet/row provenance from Phase 05 onward; design pump-association logic explicitly in Phase 07 | Open |
| RSK-004 | Tesseract native binary/tessdata dependency varies across developer/CI environments | Environment | Medium | Medium | Externalize Tesseract path/tessdata configuration via Spring properties; document OS setup clearly; consider Docker only if justified | Open |
| RSK-005 | Large or malformed uploaded files cause memory exhaustion (OOM) or security issues | Security/Perf | Medium | High | Enforce upload size limits, MIME/signature checks, path traversal sanitization, streaming/bounded parsing, and deterministic temp file cleanup in Phase 04 | Open |
| RSK-006 | Unit conversions alter original tender numerical values or introduce rounding errors | Data Integrity | Medium | High | Preserve original raw values and units alongside any normalized values; test numerical preservation strictly in Phase 06 | Open |
