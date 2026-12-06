# Configuration Guide: Tender Intelligence System (TIS)

All runtime configuration is defined in `src/main/resources/application.yml` and bound to validated `@ConfigurationProperties` records (`AppProperties`, `UploadProperties`, `ParsingProperties`, `OcrProperties`). No environment-specific paths or credentials are hardcoded.

---

## 1. Server & Logging Properties

| Property | Env Variable | Default | Purpose / Allowed Values | Effect on Runtime Behavior |
|---|---|---|---|---|
| `server.port` | `SERVER_PORT` | `8080` | TCP port (valid port `1`–`65535`) | Embedded Tomcat HTTP listening port |
| `spring.application.name` | `TIS_APP_NAME` | `tender-intelligence-system` | Non-blank application name | Reported in `/api/v1/health` and logs |
| `tis.app.name` | *(mirrors `spring.application.name`)* | `${spring.application.name}` | `@NotBlank` validated | Passed to `HealthService` |
| `server.error.include-stacktrace` | — | `never` | `never` | Suppresses stack traces in default error fallback |
| `server.error.include-message` | — | `never` | `never` | Suppresses raw exception messages |
| `server.error.include-binding-errors` | — | `never` | `never` | Suppresses raw binding details |
| `management.endpoints.web.exposure.include` | — | `health` | Actuator endpoint list | Exposes `/actuator/health` |
| `management.endpoint.health.show-details` | — | `never` | `never` | Prevents internal environment leakage on `/actuator/health` |
| `logging.level.root` | `LOG_LEVEL_ROOT` | `INFO` | Standard Logback levels | Root logger verbosity |
| `logging.level.com.tis.tenderintelligence` | `LOG_LEVEL_APP` | `INFO` | Standard Logback levels | Application logger verbosity |

---

## 2. Multipart & Upload Validation (`tis.upload`, `spring.servlet.multipart`)

| Property | Env Variable | Default | Constraints / Allowed Values | Effect on Runtime Behavior |
|---|---|---|---|---|
| `spring.servlet.multipart.enabled` | — | `true` | `true` / `false` | Enables multipart request parsing |
| `spring.servlet.multipart.max-file-size` | `TIS_UPLOAD_MAX_FILE_SIZE` | `10MB` | Spring `DataSize` | Servlet-level max uploaded file size (`413 FILE_TOO_LARGE` when exceeded) |
| `spring.servlet.multipart.max-request-size` | `TIS_UPLOAD_MAX_REQUEST_SIZE` | `12MB` | Spring `DataSize` | Total HTTP multipart request limit |
| `tis.upload.max-file-size-bytes` | `TIS_UPLOAD_MAX_SIZE_BYTES` | `10485760` | `@Positive` long bytes | Service-level file size check in `FileValidationService` |
| `tis.upload.allowed-extensions` | — | `[pdf, xlsx, xls]` | `@NotEmpty` list | Lowercase file extension whitelist enforced before magic-byte inspection |

---

## 3. Document Parsing & Staging (`tis.parsing`)

| Property | Env Variable | Default | Constraints / Allowed Values | Effect on Runtime Behavior |
|---|---|---|---|---|
| `tis.parsing.temp-dir` | `TIS_PARSING_TEMP_DIR` | `${java.io.tmpdir}/tis-parsing` | Directory path (created automatically) | Isolated staging folder for `tis-parse-*` and `tis-ocr-*.png` temp files (deleted in `finally`) |
| `tis.parsing.max-pdf-pages` | `TIS_PARSING_MAX_PDF_PAGES` | `100` | `@Positive` integer | Rejects PDFs with more pages than limit via `422 DOCUMENT_PARSING_FAILED` |
| `tis.parsing.pdf-in-memory-threshold-bytes` | `TIS_PARSING_PDF_MEMORY_BYTES` | `2097152` | `@Positive` long bytes | PDFBox `MemoryUsageSetting.setupMixed` in-memory threshold before disk cache |
| `tis.parsing.min-text-chars-per-page` | `TIS_PARSING_MIN_TEXT_CHARS` | `20` | `@Min(1)` integer | Pages with fewer trimmed characters trigger `OcrEngine` fallback |

---

## 4. OCR CLI Adapter (`tis.ocr`)

| Property | Env Variable | Default | Constraints / Allowed Values | Effect on Runtime Behavior |
|---|---|---|---|---|
| `tis.ocr.enabled` | `TIS_OCR_ENABLED` | `true` | `true` / `false` | When `false`, `TesseractCliOcrService.isAvailable()` returns `false` immediately without spawning a subprocess |
| `tis.ocr.executable-path` | `TIS_OCR_EXECUTABLE` | `tesseract` | `@NotBlank` command/path | Binary invoked via `ProcessBuilder` (`--version` probe and OCR execution) |
| `tis.ocr.tessdata-path` | `TIS_OCR_TESSDATA_PATH` | `""` (empty) | Optional directory path | When non-blank, passes `--tessdata-dir <path>` to `tesseract` |
| `tis.ocr.language` | `TIS_OCR_LANGUAGE` | `eng` | `@NotBlank` Tesseract lang code | Passes `-l <language>` to `tesseract` |
| `tis.ocr.dpi` | `TIS_OCR_DPI` | `200` | `@Positive` integer | Requested PDFBox render DPI (automatically scaled down if page dimensions exceed image bounds) |
| `tis.ocr.max-image-width` | `TIS_OCR_MAX_IMAGE_WIDTH` | `4000` | `@Positive` pixels | Upper width guard enforced on rendered OCR images |
| `tis.ocr.max-image-height` | `TIS_OCR_MAX_IMAGE_HEIGHT` | `4000` | `@Positive` pixels | Upper height guard enforced on rendered OCR images |
| `tis.ocr.timeout-seconds` | `TIS_OCR_TIMEOUT_SECONDS` | `30` | `@Positive` seconds | Max wait before forcibly destroying `tesseract` process and raising `OcrProcessingException` |
