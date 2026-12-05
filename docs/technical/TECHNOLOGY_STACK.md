# Technology Stack: Tender Intelligence System (TIS)

**Last Updated:** 2026-12-06  
**Status:** Approved Baseline (Subject to compatibility verification against official Challenge 2 specification)

---

## 1. Core Stack

| Layer | Technology | Purpose |
|---|---|---|
| Language | **Java 21 (LTS)** | Primary backend language |
| Framework | **Spring Boot 3.x** | REST APIs, DI, configuration, validation, testing |
| Build Tool | **Apache Maven** | Dependency management, build lifecycle, `mvn test` / `mvn verify` |
| PDF Parsing | **Apache PDFBox** | Text extraction from PDFs and page rendering for OCR |
| Excel Parsing | **Apache POI** | Extraction from `.xlsx` and `.xls` spreadsheets |
| OCR Engine | **Tesseract OCR** (e.g., Tess4J / CLI wrapper to be finalized in Phase 02/05) | Text recognition from scanned PDF pages |
| JSON Serialization | **Jackson** | Structured JSON serialization/deserialization |
| Validation | **Jakarta Validation** | Declarative constraint validation on DTOs and output models |

---

## 2. Testing & Tooling

| Category | Tool |
|---|---|
| Unit & Integration Testing | **JUnit 5**, **Mockito**, **Spring Boot Test** |
| Version Control | **Git**, **GitHub** |
| Manual API Testing | **Postman** |
| Containerization | **Docker** *(Only if justified by implementation/OCR environment requirements)* |

---

## 3. Explicitly Excluded Technologies

To keep the system simple, maintainable, and aligned with a modular monolithic design, the following are **excluded** unless explicitly mandated by the official specification:
- Microservices architecture
- Apache Kafka / external message brokers
- Redis / external distributed caches
- Kubernetes
