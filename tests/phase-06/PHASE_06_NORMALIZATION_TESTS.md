# Phase 06 Test & Normalization Documentation

**Phase:** Phase 06 — Text Normalization (`TIS-009`)  
**Status:** `VERIFIED`  
**Last Updated:** 2026-12-06

---

## 1. Normalization Architecture

```text
ParsedDocument (Phase 5)
   │
   ▼
TextNormalizationService
   ├── 1. WhitespaceNormalizer (Unicode NFC, invisible chars, spaces/tabs/NBSP, CRLF/LF, punctuation spacing, paragraph preservation)
   ├── 2. UnitNormalizer       (Conservative unit-label standardization; zero physical conversion or numeric changes)
   └── 3. WhitespaceNormalizer (Final cleanup pass guaranteeing idempotency)
   │
   ▼
NormalizedDocument
   └── List<NormalizedTextBlock> (originalText, normalizedText, unchanged SourceLocation, ocrApplied)
```

---

## 2. Normalization Rules & Limitations

### Whitespace & Unicode Rules (`WhitespaceNormalizer`)
- Applies **Unicode NFC** (`Normalizer.Form.NFC`) so composed characters (`°C`, `µm`, `±`, `≤`, `≥`, `×`, `m³`, `Ω`, `₹`) remain intact (unlike NFKC).
- Strips zero-width invisible characters (`\u200B`, `\u200C`, `\u200D`, `\u2060`, `\uFEFF`).
- Replaces non-breaking and Unicode spaces (`\u00A0`, `\u2000`–`\u200A`, `\u202F`, `\u205F`, `\u3000`) with ASCII `' '`.
- Normalizes `\r\n` / `\r` → `\n`, collapses horizontal `[ \t]+` → `' '`, trims per-line edges, removes spaces directly before `,`, `:`, `;` in safe word/number contexts, and collapses `3+` consecutive newlines into `\n\n` (preserving single line breaks and paragraph breaks).
- Never merges separate PDF pages or independent Excel cells.

### Unit Normalization Rules (`UnitNormalizer`)
- `KW`, `K.W.`, `kw` → `kW`
- `hp`, `H.P.` → `HP`
- `gpm`, `G.P.M.` → `GPM`
- `M3/Hr`, `m3/hr`, `m3/h`, `m³/hr`, `M³/H` → `m³/h`
- `psi`, `P.S.I.` → `PSI`
- `RPM`, `R.P.M.` → `rpm`
- `Deg C`, `deg. c`, `° C`, `℃` → `°C`
- `BAR`, `Bar` → `bar` (only when preceded by numeric/unit context like `16 BAR` or `(BAR)`, avoiding English words such as `BAR CHART`)

### Unit Normalization Limitations
- **No Physical Conversions:** `150 GPM` is never converted to `m³/h`; `16 bar` is never converted to `PSI`.
- **Ambiguous / Domain-Specific Abbreviations:** Standalone `m3` (without `/h` or `/hr`), `bar` inside uppercase prose without numeric context, and ambiguous fractions (`100/120`) are intentionally left untouched to prevent false positives.

---

## 3. Test Cases & Actual Results

Executed via `mvn clean test` and `mvn clean package` (`2026-12-06`):
- **`WhitespaceNormalizerTest` (5/5 passed):** Multiple spaces, tabs, NBSP, leading/trailing spaces, CRLF/LF, repeated blank lines, invisible chars, NFC + preserved symbols (`°C`, `µm`, `±`, `≤`, `≥`, `×`, `m³`, `Ω`, `₹`), null/blank safety, idempotency.
- **`UnitNormalizerTest` (4/4 passed):** `kW`, `HP`, `GPM`, `m³/h`, `bar`, `PSI`, `rpm`, `°C`, non-conversion of physical units, prose safety (`BAR CHART`, `item3/h`), decimal precision (`0.0045`), leading zeros (`007.50`), negative numbers (`-15.5 °C`, `-0.8 bar`), ranges (`15-85`, `15–85`), ratios (`100/120`), idempotency.
- **`TextNormalizationServiceTest` (4/4 passed):** Null rejection, multi-page mixed PDF (`ocrApplied` provenance, non-merging, original `ParsedDocument` immutability), multi-sheet Excel (`sheetName`, `rowNumber`, `columnNumber`, `cellReference` preserved separately), empty/null/blank block safety, idempotency.
- **Full Regression Suite:** **65/65 tests passing** (`Failures: 0, Errors: 0, Skipped: 0`).
