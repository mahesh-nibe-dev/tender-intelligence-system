# Technology Stack: Tender Intelligence System (TIS)

**Last Updated:** 2026-12-06  
**Status:** Phase 2 Baseline Stack (`PROPOSED` items marked explicitly; subject to Challenge 2 confirmation)

---

## 1. Core Application Stack

| Layer | Technology | Rationale | Decision Ref |
|---|---|---|---|
| **Language** | **Java 21 (LTS)** | Strong static typing, records/pattern matching, predictable enterprise performance | `ADR-002` |
| **Framework** | **Spring Boot 3.x** (`spring-boot-starter-web`, `spring-boot-starter-validation`) | Rapid REST controller setup, multipart handling, `@ConfigurationProperties`, DI, Jackson & Jakarta Validation | `ADR-002`, `ADR-009` |
| **Build Tool** | **Apache Maven** | Standard dependency management, lifecycle (`mvn test`, `mvn verify`, `mvn package`), conventional layout | `ADR-003` |
| **PDF Text & Render** | **Apache PDFBox** | Pure-Java Apache-licensed library for text extraction (`PDFTextStripper`) and page rendering (`PDFRenderer`) | `ADR-004` |
| **Excel Processing** | **Apache POI** (`poi`, `poi-ooxml`) | Supports both `.xlsx` (`XSSF`) and `.xls` (`HSSF`) with formula evaluation and zero macro execution | `ADR-005` |
| **OCR Engine** *(Provisional)* | **Tesseract OCR** behind `OcrEngine` interface (`ProcessBuilder` CLI or Tess4J) | Offline OCR for scanned PDFs without paid cloud OCR or external LLM dependencies; subject to host binary/`tessdata` compatibility | `ADR-006` |
| **JSON Serialization** | **Jackson** (`jackson-databind`) | Standard Spring Boot JSON serializer for structured DTO responses and error payloads | `ADR-007` |
| **DTO Validation** | **Jakarta Validation** (`jakarta.validation` + Hibernate Validator) | Declarative constraint checking on output DTOs prior to serialization | `ADR-007` |

---

## 2. Testing, Development & Deployment Tooling

| Category | Tool | Purpose |
|---|---|---|
| **Testing** | **JUnit 5**, **Mockito**, **Spring Boot Test** (`MockMvc`) | Offline unit tests, parser/extractor tests, controller slice tests, and end-to-end integration tests (`ADR-008`) |
| **Version Control** | **Git**, **GitHub** | Phase-by-phase incremental milestones and diff review |
| **API Verification** | **Postman** *(or `curl`)* | Manual API exploratory testing and demo verification |
| **Local Runtime** | **Executable Spring Boot JAR** + host Tesseract (`tesseract-ocr` + `eng`) | Practical student-friendly local development & evaluation deployment |
| **Containerization** *(Optional)* | **Docker** *(Only if needed in Phase 12)* | Optional single-container packaging only if evaluator host lacks Tesseract OCR |

---

## 3. Explicitly Excluded Technologies (`ADR-001`, `ADR-006`)

To avoid overengineering and keep the project practical and explainable:
- Microservices architecture
- Apache Kafka / external message queues
- Redis / external distributed caches
- Kubernetes orchestration
- External paid LLM APIs (not assumed or required)
- Frontend web framework (deferred to Post-MVP unless mandated by Challenge 2)
