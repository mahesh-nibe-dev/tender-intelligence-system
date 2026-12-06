# Technology Stack: Tender Intelligence System (TIS)

**Last Updated:** 2026-12-06  
**Status:** Phase 3 Foundation Active (`pom.xml` initialized on Spring Boot `3.5.9` / Java 21 target)

---

## 1. Active Technologies & Versions (Phase 3)

| Technology | Selected Version / Scope | Dependency Purpose | Reason for Selection |
|---|---|---|---|
| **Java** | **Java 21** (`<maven.compiler.release>21</maven.compiler.release>`) | Core backend language and bytecode target (built & verified on host Temurin JDK `25.0.4.1`) | LTS baseline with Java records, strong typing, and broad Spring Boot 3 compatibility |
| **Spring Boot Parent / BOM** | **Spring Boot `3.5.9`** | Manages compatible transitive versions across Spring, Jackson, Tomcat, Logback, and test libraries | Mature Spring Boot 3.x release supporting Java 21 targets and JDK 25 runtime execution |
| **Apache Maven** | **Maven `3.9.9`** | Project build, dependency resolution, compiler strictness (`-Xlint:all`), and test lifecycle | Standard Java build tool with predictable `mvn clean test` / `mvn clean package` workflow |
| **`spring-boot-starter-web`** | Managed by BOM (`3.5.9`) | REST controllers (`@RestController`, `@RestControllerAdvice`), embedded Tomcat, Jackson JSON, SLF4J/Logback | Core web/REST transport, JSON serialization, and structured logging without extra dependencies |
| **`spring-boot-starter-validation`** | Managed by BOM (`3.5.9`) | Jakarta Bean Validation (`@Validated`, `@NotBlank`, `@Valid`) for `@ConfigurationProperties` and request DTOs | Enforces declarative validation at config and HTTP boundaries (`GlobalExceptionHandler` integration) |
| **`spring-boot-starter-actuator`** | Managed by BOM (`3.5.9`) | Built-in operational `/actuator/health` readiness support | Standard production operational probe without leaking sensitive environment details (`show-details: never`) |
| **`spring-boot-starter-test`** | Managed by BOM (`3.5.9`, `test` scope) | JUnit 5, Mockito (`@MockitoBean`), AssertJ, Spring Boot Test (`@SpringBootTest`, `@WebMvcTest`, `MockMvc`) | Enables fast slice tests and full context integration tests offline |

---

## 2. Technologies Intentionally Deferred (Later Phases)

| Technology | Planned Phase | Why Deferred from Phase 3 |
|---|---|---|
| **Apache PDFBox** | Phase 05 | Document parsing is out of scope for Phase 3 foundation; avoids premature dependencies |
| **Apache POI (`poi`, `poi-ooxml`)** | Phase 05 | Spreadsheet parsing begins in Phase 05 after upload validation (Phase 04) |
| **Tesseract OCR** (`OcrEngine` adapter) | Phase 05 | Scanned PDF OCR depends on Phase 05 parser implementation and host `tessdata` check |
| **Docker** | Phase 12 *(only if justified)* | Local executable JAR runs directly without container overhead; Docker evaluated only if OCR portability requires it |

---

## 3. Explicitly Excluded Technologies (`ADR-001`, `ADR-006`)

To avoid unnecessary architectural complexity:
- Microservices architecture
- Apache Kafka / external message queues
- Redis / external distributed caches
- Kubernetes orchestration
- External paid LLM APIs
- Frontend web framework (deferred unless mandated by Challenge 2)
- Relational database / JPA (not needed for stateless MVP)
