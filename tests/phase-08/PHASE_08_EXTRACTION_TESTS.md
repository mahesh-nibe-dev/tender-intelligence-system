# Phase 08 Test & Extraction Documentation

**Phase:** Phase 08 — Bidding Condition Extraction (`TIS-011`)  
**Status:** `VERIFIED`  
**Last Updated:** 2026-12-06

---

## 1. Implemented Condition Categories

1. **`BID_SECURITY` (A):** `EMD`, `BID_SECURITY_VALIDITY`, `BID_SECURITY_EXEMPTION`, `BANK_GUARANTEE`
2. **`FINANCIAL_ELIGIBILITY` (B):** `ANNUAL_TURNOVER`, `NET_WORTH`, `PROFITABILITY`, `AUDITED_FINANCIAL_STATEMENTS`
3. **`EXPERIENCE_QUALIFICATION` (C):** `YEARS_OF_EXPERIENCE`, `SIMILAR_WORK_EXPERIENCE`, `COMPLETED_PROJECTS`, `CUSTOMER_REFERENCES`
4. **`TECHNICAL_STATUTORY_ELIGIBILITY` (D):** `ISO_CERTIFICATION`, `QUALITY_PRODUCT_CERTIFICATION`, `OEM_AUTHORIZATION`, `GST_REGISTRATION`, `PAN_REGISTRATION`, `STATUTORY_REGISTRATION`
5. **`SUBMISSION_DEADLINE` (E):** `BID_SUBMISSION_DEADLINE`, `TECHNICAL_BID_SUBMISSION`, `FINANCIAL_BID_SUBMISSION`, `TENDER_VALIDITY`, `PRE_BID_MEETING`, `BID_OPENING_DATE`, `DOCUMENT_SUBMISSION`
6. **`COMMERCIAL_CONDITIONS` (F):** `PAYMENT_TERMS`, `ADVANCE_PAYMENT`, `RETENTION_MONEY`, `LIQUIDATED_DAMAGES`, `PERFORMANCE_SECURITY`, `DELIVERY_PERIOD`, `WARRANTY_PERIOD`, `DEFECT_LIABILITY_PERIOD`
7. **`CONTRACTUAL_CONDITIONS` (G):** `INSPECTION_TESTING`, `INSTALLATION_COMMISSIONING`, `AFTER_SALES_MAINTENANCE`, `PENALTY_CONDITION`, `TERMINATION_CONDITION`, `OTHER_CONTRACTUAL_OBLIGATION`
8. **`OTHER_BIDDING_CONDITIONS` (H):** `OTHER_CONDITION`, `UNCLASSIFIED`

---

## 2. Classification, Extraction, Ambiguity & Conflict Behavior

- **Pipeline:** `NormalizedDocument` → section/row logical line builder (Excel `(sheetName, rowNumber)` label+value pairing preserving value cell `SourceLocation`) → sentence/semicolon clause splitting (abbreviations and decimals protected) → pump technical spec exclusion → rule/pattern matchers → conservative deduplication & conflict resolution → `BiddingConditionExtractionResult`.
- **Precision Preservation:** Monetary values (`5,00,000`, `2,50,000.00`), scales (`INR crore`, `INR lakh`), percentages (`0.50%`, `5.0%`, `10%`), durations (`12-16 weeks`), and dates (`2026-12-20 14:00 UTC`, `20/12/2026 14:00 IST`) are preserved as exact raw `String`s without conversion or rounding.
- **Technical Spec Exclusion:** Lines matching pump tags or pump technical labels (`Flow rate`, `TDH`, `Motor power`, `Casing`, `Impeller`, `API 610`, `IP55`, `400V/50Hz`, etc.) without commercial/bidding cue words are excluded.
- **Missing & Ambiguous Handling:** Absent core categories (`A`–`G`) are listed in `missingCategories` without fabricating conditions; explicit missing values (`Not specified`, `N/A`, `Nil`) map to `ExtractionStatus.MISSING`; `"TBD"` placeholders and unclarified multi-year turnover clauses (`"annual turnover of INR 5 crore ... during the previous three years"`) map to `ExtractionStatus.AMBIGUOUS`; unclassifiable bidder obligation sentences go to `unresolvedConditions` with warnings.
- **Conflict & Deduplication:** Repeated identical values on single-valued condition types are deduplicated conservatively (distinct lot/package/schedule scopes remain separate); differing values for single-valued condition types (e.g. `INR 5 lakh` vs `INR 7 lakh`) map to `ExtractionStatus.CONFLICTING` preserving all candidates and their `SourceLocation`s.

---

## 3. Known Limitations

- Currency unit equivalences (e.g., `INR 5,00,000` vs `INR 5 lakh`) are not numerically converted during conflict comparison because numeric/unit conversion rules await official confirmation (`OQ-08`).
- Complex multi-paragraph legal clauses spanning across PDF page breaks or merged multi-row table cells without repeated labels may require sentence-level review.
- Final JSON output mapping awaits Challenge 2 schema confirmation (`TIS-002B`, `OQ-02`, `AC-205`).

---

## 4. Test Cases & Actual Results

- **`BiddingConditionExtractorTest` (5/5 passed):** Covers Categories A–H, multi-value clauses, precision preservation (`0.50%`, `2.00`, `12-16 weeks`, dates), technical pump spec exclusion, `MISSING`, `AMBIGUOUS`, and `UNCLASSIFIED` clauses.
- **`BiddingConditionExtractionServiceTest` (5/5 passed):** Covers multi-page PDF provenance, Excel cell provenance (`Commercial!B2`..`B5`), missing categories, `CONFLICTING` candidates preserving all sources, conservative deduplication + multi-lot scope isolation, empty/null handling, and Phase 6 → Phase 8 integration.
- **`TenderIntelligenceApplicationTests` (2/2 passed):** Asserts `BiddingConditionExtractionService` Spring bean wiring alongside Phases 3–7.
- **Full Regression Suite (`mvn clean test` & `mvn clean package`):** **88/88 tests passed** (`Failures: 0, Errors: 0, Skipped: 0`).
