# Phase 07 Test & Extraction Documentation

**Phase:** Phase 07 — Pump Requirement Extraction (`TIS-010`)  
**Status:** `VERIFIED`  
**Last Updated:** 2026-12-06

---

## 1. Extraction Pipeline & Association Strategy

```text
NormalizedDocument (Phase 6)
   │
   ▼
PumpRequirementExtractionService
   ├── Excel blocks: group adjacent label + value cells on the same (sheetName, rowNumber) keeping value cell SourceLocation
   ├── PDF blocks: split line-by-line preserving pageNumber SourceLocation
   ├── PumpIdentifierExtractor: tags (P-101, P-102A, P-101A/B, PU-01, Pump #2), descriptions, pumpType, quantity, dutyStandby
   ├── Context Association:
   │     - Single pump identifier activates that pump context
   │     - Multi-pump summary line (2+ tags on one line) clears active context to avoid guessing
   │     - Orphan parameters with no active pump context go to unresolvedParameters (AMBIGUOUS)
   └── PumpParameterExtractor:
         - Hydraulic, Motor, Materials (assigned vs unassigned), Operating Conditions, Additional Specs
         - Duplicate same values deduplicated; differing values on same pump flagged CONFLICTING preserving all candidates + sources
         - Absent core fields recorded in missingCoreFields (zero fabrication)
```

---

## 2. Known Limitations

- Horizontal multi-column Excel comparison matrices (where column B = `P-101` and column C = `P-102` on a header row with parameter values stacked below) are not automatically transposed; such multi-tag header rows safely mark the context ambiguous rather than guessing column assignments.
- Unlabeled numeric values without units or recognizable parameter labels are ignored rather than guessed.
- Final output field mapping awaits official Challenge 2 schema confirmation (`OQ-02`, `AC-204`).

---

## 3. Test Cases & Actual Results

Executed via `mvn clean test` and `mvn clean package` (`2026-12-06`):
- **`PumpIdentifierExtractorTest` (3/3 passed):** Multiple tag formats (`P-101`, `P-102A/B`, `PU-01`, `Pump #2`), exclusion of standards/ratings (`API 610`, `IP55`, `SS316L`, `400V/50Hz`), descriptions, types, quantity, duty/standby, formatted-number-safe clause splitting.
- **`PumpParameterExtractorTest` (4/4 passed):** Hydraulic & motor extraction with precision/leading zeros (`0.0045 bar`, `007.50 kW`), assigned vs. unassigned materials (`Casing`, `Impeller`, `Shaft`, `Mechanical seal`, `Material: SS316L`), operating conditions (`fluid`, `15-85 °C`, `viscosity`, `SG`, `NPSHa`, `solids`, `pH 6.5-8.5`), technical identifier preservation (`API 610`, `IP55`, `400V/50Hz`), and bidding-clause exclusion.
- **`PumpRequirementExtractionServiceTest` (6/6 passed):** Single pump with missing fields, multi-pump isolation (`P-101`, `P-102A`, `P-102B`), conflict detection preserving both candidates + sources (`150 GPM` vs `160 GPM`), ambiguous parameter isolation into `unresolvedParameters`, Excel row/cell provenance (`PumpSpecs!B4`, `B5`, `A6`), empty/null handling, and Phase 6 → Phase 7 integration.
- **Full Regression Suite:** **78/78 tests passing** (`Failures: 0, Errors: 0, Skipped: 0`).
