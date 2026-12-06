# Technology Stack: Tender Intelligence System (TIS)

**Last Updated:** 2026-12-06  
**Status:** Phase 5 Active (`pom.xml` on Spring Boot `3.5.9`, Java 21 target, PDFBox `3.0.4`, Apache POI `5.4.0`)

---

## 1. Active Technologies & Versions (Phases 3–5)

| Technology | Selected Version / Scope | Dependency Purpose | Reason for Selection |
|---|---|---|---|
| **Java** | **Java 21** (`<maven.compiler.release>21</maven.compiler.release>`) | Core backend language and bytecode target (built & verified on host Temurin JDK `25.0.4.1`) | LTS baseline with Java records, strong typing, and Spring Boot 3 compatibility |
| **Spring Boot Parent / BOM** | **Spring Boot `3.5.9`** | Manages compatible transitive versions across Spring, Jackson, Tomcat, Logback, and test libraries | Mature Spring Boot 3.x release supporting Java 21 targets and JDK 25 runtime execution |
| **Apache Maven** | **Maven `3.9.9`** | Project build, dependency resolution, compiler strictness (`-Xlint:all`), and test lifecycle | Standard Java build tool with predictable `mvn clean test` / `mvn clean package` workflow |
| **`spring-boot-starter-web`** | Managed by BOM (`3.5.9`) | REST controllers, embedded Tomcat, Jackson JSON, SLF4J/Logback | Core web/REST transport, JSON serialization, and structured logging |
| **`spring-boot-starter-validation`** | Managed by BOM (`3.5.9`) | Jakarta Bean Validation (`@Validated`, `@NotBlank`, `@Valid`) for `@ConfigurationProperties` and DTOs | Enforces declarative validation at config and HTTP boundaries |
| **`spring-boot-starter-actuator`** | Managed by BOM (`3.5.9`) | Built-in operational `/actuator/health` readiness support | Standard production operational probe (`show-details: never`) |
| **`org.apache.pdfbox:pdfbox`** | **`3.0.4`** | PDF 3.x `Loader.loadPDF`, `PDFTextStripper`, `PDFRenderer`, encrypted/corrupt detection | Pure-Java Apache-licensed library for digital PDF extraction and scanned page rendering |
| **`org.apache.poi:poi` & `poi-ooxml`** | **`5.4.0`** | Unified `WorkbookFactory`, `HSSF` (`.xls`), `XSSF` (`.xlsx`), `DataFormatter`, `FormulaEvaluator` | Standard Java Excel library preserving `ZipSecureFile` zip-bomb defaults without macro execution |
| **Tesseract CLI (`OcrService`)** *(Provisional)* | Host CLI via `ProcessBuilder` (`TesseractCliOcrService`) | Offline OCR for scanned PDF pages (`--tessdata-dir`, timeout, bounded dimensions) | Avoids fragile native Tess4J JNI loading when Tesseract is absent; easily swappable behind `OcrService` (`ADR-012`) |
| **`spring-boot-starter-test`** | Managed by BOM (`3.5.9`, `test` scope) | JUnit 5, Mockito (`@MockitoBean`), AssertJ, Spring Boot Test (`@SpringBootTest`, `@WebMvcTest`, `MockMvc`) | Enables fast slice tests and full context integration tests offline |

---

## 2. Technologies Intentionally Deferred (Later Phases)

| Technology | Planned Phase | Why Deferred |
|---|---|---|
| **Tess4J** | Deferred / Optional | `ProcessBuilder` CLI adapter behind `OcrService` avoids native DLL issues when Tesseract is absent |
| **Docker** | Phase 12 *(only if justified)* | Local executable JAR runs directly; Docker evaluated only if OCR portability requires it |

---

## 3. Explicitly Excluded Technologies (`ADR-001`, `ADR-006`)

Microservices, Apache Kafka, Redis, Kubernetes, external paid LLM APIs, embeddings/vector DBs, frontend frameworks, and relational databases are excluded for MVP.
