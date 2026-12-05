# System Architecture: Tender Intelligence System (TIS)

**Status:** Baseline Architecture (Phase 02 Not Yet Finalized — Pending Phase 01 Official Specification)  
**Last Updated:** 2026-12-06

---

## 1. Architectural Style

The Tender Intelligence System (TIS) uses a **Modular Monolithic Architecture** implemented on **Java 21** and **Spring Boot 3**.

### Rationale
- Keeps ingestion, parsing, normalization, domain extraction, validation, and JSON serialization within a single deployable unit.
- Avoids premature distributed complexity (no microservices, Kafka, Redis, or Kubernetes).
- Enforces strict separation of concerns via layered packages and clean internal interfaces.

---

## 2. High-Level Layered Structure

```text
[ REST Client / Postman ]
           │
           ▼
   ( controller / dto )        <-- HTTP Layer, Multipart Upload, Request/Response Mapping
           │
           ▼
       ( service )             <-- Orchestration, Temp File Lifecycle, Workflow Coordination
           │
     ┌─────┴─────┬──────────────┐
     ▼           ▼              ▼
 ( parser )  ( extractor )  ( validation )
     │           │              │
     └─────┬─────┴──────────────┘
           ▼
       ( model )               <-- Internal Domain Representations & Provenance
           │
  Cross-Cutting: ( config ), ( exception ), ( util )
```

---

## 3. Package Layout (`com.tis.tenderintelligence`)

| Package | Responsibility |
|---|---|
| `config` | Externalized configuration properties (upload limits, temp storage path, Tesseract settings, Jackson config) |
| `controller` | REST endpoints accepting HTTP requests and returning standardized response DTOs |
| `service` | Business workflow orchestration from upload validation through extraction and JSON assembly |
| `parser` | Format-specific document readers (PDFBox, Apache POI, Tesseract OCR) producing raw text/table blocks with source references |
| `extractor` | Domain extraction engines for pump technical requirements and bidding conditions |
| `model` | Internal domain entities (parsed segments, pump specs, bidding conditions, source references) |
| `dto` | Public API request/response and error payload objects |
| `validation` | Input file validation and Jakarta Validation checks on output models |
| `exception` | Custom domain exceptions and centralized `@RestControllerAdvice` exception handler |
| `util` | Stateless reusable helpers (unit helpers, filename sanitization, text utilities) |

---

## 4. Security & Operational Guardrails

- **Upload Validation:** Enforce allowed extensions/MIME signatures and configurable max file sizes.
- **Path Traversal Prevention:** Never trust client-supplied filenames for filesystem paths; generate controlled UUID-based temp filenames within an isolated temp directory.
- **Non-Execution:** Uploaded documents are parsed strictly as passive data; macros/embedded scripts are never executed.
- **Sensitive Data Hygiene:** Avoid logging full tender text or sensitive commercial contents at `INFO` or `ERROR` levels.
- **Resource Cleanup:** Temporary files must be deleted deterministically via `try/finally` blocks after processing.

---

## 5. Pending Specification Alignment

Final architectural sign-off in Phase 02 depends on reviewing the official **Analyzer Technologies Challenge 2** specification to confirm:
- Synchronous vs. asynchronous job processing needs.
- Batch vs. single-document upload expectations.
- Exact output schema and any persistence requirements.
