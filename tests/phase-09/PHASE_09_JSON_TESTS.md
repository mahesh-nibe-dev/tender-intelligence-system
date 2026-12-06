# Phase 09 Test & Structured JSON Generation Documentation

**Phase:** Phase 09 — Structured JSON Generation (`TIS-012`)  
**Status:** `VERIFIED` (Provisional Schema `"provisional-1.0"` — Official Challenge 2 Schema Pending `TIS-002B`)  
**Last Updated:** 2026-12-06

---

## 1. Provisional Response Schema & Model Responsibilities

- **`TenderExtractionResponse`** (`schemaVersion = "provisional-1.0"`): Top-level validated DTO combining `document`, `extractionSummary`, `pumpRequirements`, `biddingConditions`, `biddingConditionsByCategory`, `missingBiddingCategories`, `unresolvedItems`, and `warnings`.
- **`DocumentMetadata`**: Holds `fileName`, `format` (`DocumentFormat`), `parsingStatus` (`ParsingStatus` — degraded to `PARTIAL_SUCCESS` if either upstream phase reported `PARTIAL_SUCCESS`), and ISO-8601 `processedAt` (`Instant`).
- **`ExtractionSummary`**: Computes consistent counts across both engines (`pumpCount`, `biddingConditionCount`, `unresolvedParameterCount`, `unresolvedConditionCount`, `totalUnresolvedCount`, `conflictCount`, `warningCount`).
- **`UnresolvedItem`**: Preserves unresolved Phase 7 `ExtractedParameter` (`domain = "PUMP_PARAMETER"`) and Phase 8 `BiddingCondition` (`domain = "BIDDING_CONDITION"`) entries without losing category, type, raw text/value, unit, status, context, reason, or `SourceLocation`.
- **`ExtractionWarning`**: Preserves non-fatal warnings while deduplicating identical upstream messages shared between Phase 7 and Phase 8 (`DOCUMENT_PIPELINE`) vs. engine-specific warnings (`PUMP_EXTRACTION`, `BIDDING_EXTRACTION`).

---

## 2. Jackson Serialization, Validation, Provenance & Limitations

- **Jackson Serialization:** Uses Spring Boot's auto-configured `ObjectMapper` (`JavaTimeModule` enabled, `WRITE_DATES_AS_TIMESTAMPS = false`, `@JsonFormat(shape = JsonFormat.Shape.STRING)` on `Instant`). Preserves exact raw `String` values (`"150.00"`, `"007.50"`, `"0.50"`, `"15-85"`, `"5,00,000"`), enum names, nested conflict arrays, explicit `null` missing scalar fields, empty `[]`/`{}` collections, and `@JsonInclude(NON_NULL)` PDF/Excel `SourceLocation` objects without circular references.
- **Validation Rules:** `StructuredJsonGenerationService.validateResponse(...)` enforces Jakarta Bean Validation constraints (`@NotBlank`, `@NotNull`, `@Min(0)`, `@Valid`) plus domain integrity checks (cross-result `documentName`/`documentFormat` agreement, pump identifier presence, valid PDF/Excel `SourceLocation` preservation) prior to serialization, throwing `OutputValidationException` (`ErrorCode.OUTPUT_VALIDATION_FAILED`, HTTP `500`) on invalid internal output states while allowing valid zero-pump, empty-condition, `MISSING`, `AMBIGUOUS`, and `CONFLICTING` outcomes.
- **Official Schema Dependency & Known Limitations:** Exact top-level JSON field names, nesting, and unit-conversion requirements await official Analyzer Technologies Challenge 2 confirmation (`TIS-002B`, `OQ-02`, `OQ-08`, `AC-205`). No official compliance is claimed for `"provisional-1.0"`.

---

## 3. Test Cases & Actual Results

- **`TenderExtractionResponseValidationTest` (6/6 passed):** Zero pumps/zero conditions, mismatched metadata rejection, Jakarta validation failures (`schemaVersion`, `DocumentMetadata`), missing identity/`SourceLocation` rejection, null collections & null element handling, and legitimate `MISSING`/`PARTIAL_SUCCESS`/shared-warning outcomes.
- **`StructuredJsonGenerationServiceTest` (3/3 passed):** Full Phase 6 → Phase 7 → Phase 8 → Phase 9 Jackson JSON tree assertions (PDF provenance, `Instant` ISO-8601 + tender dates, numeric string precision `"150.00"`, `"007.50"`, `"0.50"`, `"15-85"`, `"5,00,000"`, `CONFLICTING` candidates, Excel cell provenance `B2`/`B3`, unresolved items from both domains, warning deduplication, deterministic serialization on empty tenders).
- **`TenderIntelligenceApplicationTests` (2/2 passed):** Asserts `StructuredJsonGenerationService` Spring wiring.
- **Full Regression Suite (`mvn clean test` & `mvn clean package`):** **97/97 tests passed** (`Failures: 0, Errors: 0, Skipped: 0`).
