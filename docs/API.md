# API Reference: Tender Intelligence System (TIS)

**Schema Version:** `provisional-1.0` *(Provisional contract pending official Challenge 2 specification — `TIS-002B`)*

**Base URL (Default Local):** `http://localhost:8080`

---

## 1. Endpoints Summary

| Method | Path | Purpose | Status |
|---|---|---|---|
| `POST` | `/api/v1/tenders/analyze` | **Primary endpoint:** End-to-end validation, parsing, OCR delegation, normalization, extraction, and JSON validation | Implemented (Provisional) |
| `POST` | `/api/v1/documents/parse` | Diagnostics: Validate and extract raw text/cells with `SourceLocation` | Implemented (Provisional) |
| `POST` | `/api/v1/documents/upload` | Diagnostics: Validate upload constraints and return file metadata | Implemented (Provisional) |
| `GET` | `/api/v1/health` | Service readiness check | Implemented |

---

## 2. Primary Endpoint: `POST /api/v1/tenders/analyze`

### Request Specification
- **Content-Type:** `multipart/form-data`
- **Required Form Part:** `file`
- **Accepted Extensions & Magic Signatures:**
  - `.pdf` — `%PDF-` header
  - `.xlsx` — OOXML ZIP signature (`PK\x03\x04`) containing `[Content_Types].xml` and `xl/workbook.xml`
  - `.xls` — OLE2 compound binary signature (`D0 CF 11 E0 A1 B1 1A E1`)
- **Upload Constraints (Default):**
  - Max file size: `10MB` (`tis.upload.max-file-size-bytes=10485760`, `spring.servlet.multipart.max-file-size=10MB`)
  - Max multipart request size: `12MB` (`spring.servlet.multipart.max-request-size=12MB`)
  - Filenames with `..`, `/`, `\`, control characters, or blank names are rejected (`400 INVALID_FILENAME`)
  - `Content-Type` header on the part must not contradict detected format (`application/octet-stream` is permitted when extension + magic bytes match)

### Example Requests

**cURL (Linux/macOS or Git Bash):**
```bash
curl -X POST "http://localhost:8080/api/v1/tenders/analyze" \
  -F "file=@sample-tender.pdf;type=application/pdf"
```

**Windows CMD / PowerShell (`curl.exe`):**
```cmd
curl.exe -X POST "http://localhost:8080/api/v1/tenders/analyze" -F "file=@sample-tender.pdf;type=application/pdf"
```

**Excel (`.xlsx`) upload:**
```cmd
curl.exe -X POST "http://localhost:8080/api/v1/tenders/analyze" -F "file=@pump-schedule.xlsx;type=application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
```

### Success Response (`200 OK`, `application/json`)

Returns `TenderExtractionResponse`:

```json
{
  "schemaVersion": "provisional-1.0",
  "document": {
    "fileName": "pump-tender-e2e.pdf",
    "format": "PDF",
    "parsingStatus": "SUCCESS",
    "processedAt": "2026-12-06T09:15:00Z"
  },
  "extractionSummary": {
    "pumpCount": 1,
    "biddingConditionCount": 2,
    "unresolvedParameterCount": 0,
    "unresolvedConditionCount": 0,
    "totalUnresolvedCount": 0,
    "conflictCount": 0,
    "warningCount": 0
  },
  "pumpRequirements": [
    {
      "pumpTag": "P-101",
      "description": "Centrifugal Pump",
      "pumpType": "Centrifugal",
      "quantity": null,
      "dutyStandby": null,
      "hydraulicParameters": [
        {
          "parameterType": "FLOW_RATE",
          "parameterName": "Flow Rate",
          "rawValue": "150.00 m³/h",
          "numericValue": "150.00",
          "unit": "m³/h",
          "status": "EXTRACTED",
          "source": { "pageNumber": 1 },
          "conflictingValues": [],
          "note": null
        },
        {
          "parameterType": "HEAD",
          "parameterName": "Head",
          "rawValue": "45 m",
          "numericValue": "45",
          "unit": "m",
          "status": "EXTRACTED",
          "source": { "pageNumber": 1 },
          "conflictingValues": [],
          "note": null
        }
      ],
      "motorParameters": [
        {
          "parameterType": "MOTOR_POWER",
          "parameterName": "Motor Power",
          "rawValue": "007.50 kW",
          "numericValue": "007.50",
          "unit": "kW",
          "status": "EXTRACTED",
          "source": { "pageNumber": 1 },
          "conflictingValues": [],
          "note": null
        }
      ],
      "materialSpecifications": [],
      "operatingConditions": [
        {
          "parameterType": "OPERATING_TEMPERATURE",
          "parameterName": "Operating Temperature",
          "rawValue": "15-85 °C",
          "numericValue": "15-85",
          "unit": "°C",
          "status": "EXTRACTED",
          "source": { "pageNumber": 1 },
          "conflictingValues": [],
          "note": null
        }
      ],
      "additionalRequirements": [],
      "missingCoreFields": ["materialSpecifications"],
      "sourceLocations": [{ "pageNumber": 1 }]
    }
  ],
  "biddingConditions": [
    {
      "category": "BID_SECURITY",
      "conditionType": "EMD",
      "conditionName": "Earnest Money Deposit (EMD)",
      "originalText": "Bidder must submit an EMD of INR 5,00,000 valid for 180 days.",
      "extractedValue": "5,00,000",
      "unit": "INR",
      "status": "EXTRACTED",
      "source": { "pageNumber": 2 },
      "context": "Bid Security",
      "conflictingConditions": [],
      "note": null
    },
    {
      "category": "BID_SECURITY",
      "conditionType": "BID_SECURITY_VALIDITY",
      "conditionName": "Bid Security Validity",
      "originalText": "Bidder must submit an EMD of INR 5,00,000 valid for 180 days.",
      "extractedValue": "180",
      "unit": "days",
      "status": "EXTRACTED",
      "source": { "pageNumber": 2 },
      "context": "Bid Security",
      "conflictingConditions": [],
      "note": null
    }
  ],
  "biddingConditionsByCategory": {
    "BID_SECURITY": [
      {
        "category": "BID_SECURITY",
        "conditionType": "EMD",
        "conditionName": "Earnest Money Deposit (EMD)",
        "originalText": "Bidder must submit an EMD of INR 5,00,000 valid for 180 days.",
        "extractedValue": "5,00,000",
        "unit": "INR",
        "status": "EXTRACTED",
        "source": { "pageNumber": 2 },
        "context": "Bid Security",
        "conflictingConditions": [],
        "note": null
      }
    ]
  },
  "missingBiddingCategories": [
    "FINANCIAL_ELIGIBILITY",
    "EXPERIENCE_QUALIFICATION",
    "TECHNICAL_STATUTORY_ELIGIBILITY",
    "SUBMISSION_DEADLINE",
    "COMMERCIAL_CONDITIONS",
    "CONTRACTUAL_CONDITIONS"
  ],
  "unresolvedItems": [],
  "warnings": []
}
```

---

## 3. Auxiliary Endpoints

- **`GET /api/v1/health`** → `200 OK`:
  ```json
  {
    "status": "UP",
    "application": "tender-intelligence-system",
    "timestamp": "2026-12-06T09:15:00Z"
  }
  ```
- **`POST /api/v1/documents/upload`** → `200 OK` (`DocumentUploadResponse`: `status`, `message`, `document` with `originalFileName`, `format`, `sizeInBytes`).
- **`POST /api/v1/documents/parse`** → `200 OK` (`DocumentParsingResponse`: `documentName`, `documentFormat`, `parsingStatus`, `content`, `warnings`).

---

## 4. Standardized Error Model (`ErrorResponseDto`) & HTTP Status Mapping

All `4xx`/`5xx` errors emit:

```json
{
  "timestamp": "2026-12-06T09:15:00Z",
  "status": 503,
  "errorCode": "OCR_ENGINE_UNAVAILABLE",
  "message": "Scanned or empty-text PDF requires OCR, but Tesseract OCR is not available",
  "path": "/api/v1/tenders/analyze"
}
```

| HTTP Status | `ErrorCode` Values | Trigger Condition |
|---|---|---|
| `400` | `MISSING_FILE`, `EMPTY_FILE`, `INVALID_FILENAME`, `INVALID_FILE_SIGNATURE`, `MIME_TYPE_MISMATCH`, `INVALID_FILE`, `VALIDATION_ERROR`, `BAD_REQUEST` | Missing `file` part, 0-byte upload, traversal/null-byte/blank filename, spoofed magic bytes or non-OOXML ZIP (e.g., `.docx` renamed to `.xlsx`), explicit MIME mismatch |
| `404` | `NOT_FOUND` | Unknown URI path |
| `405` | `METHOD_NOT_ALLOWED` | Unsupported HTTP verb (e.g., `GET /api/v1/tenders/analyze`) |
| `413` | `FILE_TOO_LARGE` | File exceeds `tis.upload.max-file-size-bytes` or `spring.servlet.multipart.max-file-size` |
| `415` | `UNSUPPORTED_FILE_TYPE`, `UNSUPPORTED_MEDIA_TYPE` | Missing/disallowed extension or non-multipart `Content-Type` |
| `422` | `CORRUPTED_DOCUMENT`, `ENCRYPTED_DOCUMENT`, `DOCUMENT_PARSING_FAILED` | Damaged PDF/XLSX/XLS stream, password-protected file, or PDF exceeding `max-pdf-pages` |
| `503` | `OCR_ENGINE_UNAVAILABLE` | Scanned/image-only PDF when Tesseract CLI is disabled or unavailable |
| `500` | `OCR_PROCESSING_FAILED`, `OUTPUT_VALIDATION_FAILED`, `JSON_SERIALIZATION_FAILED`, `INTERNAL_SERVER_ERROR` | OCR subprocess failure/timeout, internal DTO validation failure, Jackson failure, unexpected runtime error |

---

## 5. Known API Limitations
- Exact endpoint path, single- vs. multi-file batching, authentication, and final JSON field names remain provisional pending the official Challenge 2 specification (`TIS-002B`).
- Live scanned-PDF OCR through `/api/v1/tenders/analyze` or `/api/v1/documents/parse` returns `503 OCR_ENGINE_UNAVAILABLE` (or `PARTIAL_SUCCESS` for mixed PDFs) on hosts without Tesseract OCR installed.
