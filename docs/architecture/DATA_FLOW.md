# Data Flow: Tender Intelligence System (TIS)

**Status:** Baseline Flow (Pending Phase 02 Finalization & Challenge 2 Specification)  
**Last Updated:** 2026-12-06

---

## 1. End-to-End Processing Pipeline

```text
1. Client Upload (HTTP Multipart)
        │
        ▼
2. Input & Security Validation
   - Check non-empty file, size bounds, allowed extension/signature
   - Sanitize metadata; allocate controlled UUID temp file
        │
        ▼
3. Document Parsing (with Provenance)
   ├── Text PDF  ──▶ Apache PDFBox ──▶ Page-indexed text segments
   ├── Excel     ──▶ Apache POI    ──▶ Sheet/Row/Cell-indexed segments
   └── Scan PDF  ──▶ PDFBox + Tesseract OCR ──▶ Page-indexed OCR segments
        │
        ▼
4. Text Normalization
   - Whitespace & encoding cleanup
   - Unit standardization (preserving original raw value + source ref)
   - Section / block organization
        │
        ├───────────────────────────────┐
        ▼                               ▼
5a. Pump Requirement Extraction    5b. Bidding Condition Extraction
   - Group specs by pump item         - Categorize clauses & criteria
   - Handle missing values            - Identify mandatory documents
   - Retain source references         - Retain source references
        │                               │
        └───────────────┬───────────────┘
                        ▼
6. Output Assembly & Validation
   - Map domain models to Challenge 2 response DTOs
   - Validate via Jakarta Validation
   - Serialize to JSON via Jackson
   - Clean up temporary files in finally block
```

---

## 2. Provenance / Source Reference Flow

Every extracted data point must retain a traceable reference back to the input document, such as:
- Document filename (sanitized logical name)
- Page number (for text PDF and scanned PDF)
- Sheet name, row index, and cell reference (for Excel workbooks)

*Exact source-reference serialization format in the final JSON response is **AWAITING SPECIFICATION REVIEW**.*
