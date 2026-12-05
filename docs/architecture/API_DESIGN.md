# API Design: Tender Intelligence System (TIS)

**Status:** Draft Placeholder — **AWAITING SPECIFICATION REVIEW**  
**Last Updated:** 2026-12-06

> [!IMPORTANT]
> Per project rules, no endpoint paths, request schemas, or output JSON field structures are invented before reviewing the official **Analyzer Technologies Challenge 2** specification.

---

## 1. Planned API Capabilities (Subject to Specification)

1. **Document Analysis / Extraction Endpoint**
   - **Purpose:** Accept one or more tender documents (`.pdf`, `.xlsx`, `.xls`, scanned PDFs, and any other Challenge 2 formats) and return extracted pump technical requirements and bidding conditions in structured JSON.
   - **Exact Route, Method, Parameters, and Payload:** **AWAITING SPECIFICATION REVIEW**.

2. **Health / Readiness Endpoint**
   - **Purpose:** Verify Spring Boot application availability during Phase 03+ verification (e.g., Spring Boot Actuator or lightweight health controller if appropriate).
   - **Details:** To be finalized in Phase 02/03.

---

## 2. Standardized Error Handling Contract (Baseline)

All error responses will be handled consistently via `@RestControllerAdvice` and return structured JSON containing:
- HTTP status code
- Error code / category
- Safe, user-readable message (no stack traces or raw file contents)
- Timestamp

| Condition | Expected HTTP Status |
|---|---|
| Missing file, empty file, invalid format, path traversal attempt | `400 Bad Request` (or `415 Unsupported Media Type`) |
| File exceeds configured upload limit | `413 Payload Too Large` |
| Corrupted / unreadable document | `422 Unprocessable Entity` (or `400 Bad Request` per final spec) |
| Internal processing failure (e.g., OCR runtime error) | `500 Internal Server Error` |

---

## 3. Output JSON Schema

- **Status:** **AWAITING SPECIFICATION REVIEW** (Official Analyzer Technologies Challenge 2 specification).
