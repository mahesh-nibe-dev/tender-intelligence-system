# Tender Intelligence System (TIS)

---

## 1. Project Overview

The **Tender Intelligence System (TIS)** is a modular monolithic Java 21 and Spring Boot 3 backend application built for pump manufacturers. Its goal is to ingest industrial tender documents (text-based PDFs, Excel spreadsheets, and scanned/image-based PDFs), extract **pump-specific technical requirements** and **bidding conditions**, validate the extracted data, and produce structured JSON with source provenance.

> [!NOTE]
> The official **Analyzer Technologies Challenge 2** specification remains the source of truth for final output JSON schemas, API upload contracts, and evaluation metrics. Unconfirmed Phase 1–2 schema details remain provisional (`TIS-002B`).

---

## 2. Business Problem

Sales Engineers at industrial pump manufacturers regularly receive multi-page RFQs and tender packages across mixed formats (PDFs, `.xlsx`/`.xls` schedules, and scanned vendor documents). Manually reading these tenders to extract pump duty parameters (flow rate, head, pressure, motor power, materials, operating conditions) and commercial bidding rules (eligibility, financial thresholds, certifications, deadlines, mandatory attachments) is slow, error-prone, inconsistent, and difficult to trace back to exact pages or spreadsheet rows. TIS automates this extraction into consistent, auditable JSON.

---

## 3. Technology Stack

### Currently Active (Phase 3 Foundation)
- **Java 21** (compiled with `--release 21`; verified on host Temurin JDK `25.0.4.1`)
- **Spring Boot `3.5.9`** (`spring-boot-starter-parent` BOM)
- **Maven `3.9.9`**
- **Spring Web** (REST APIs, embedded Tomcat, Jackson, SLF4J/Logback)
- **Spring Validation** (Jakarta Bean Validation / Hibernate Validator)
- **Spring Boot Actuator** (operational health & readiness support)
- **Spring Boot Test** (`JUnit 5`, `Mockito`, `MockMvc`, `AssertJ`)

### Deferred to Later Phases
- Apache PDFBox (Phase 05), Apache POI (Phase 05), Tesseract OCR (Phase 05)
- Extraction modules (Phases 06–08) & Challenge 2 DTO schema lock (Phase 09)

See [Technology Stack](docs/technical/TECHNOLOGY_STACK.md) for full details and rationale.

---

## 4. Current Implementation Status

- **Phase 01 (Requirement Analysis):** Baseline complete with documented assumptions (`TIS-002A`); official Challenge 2 reconciliation (`TIS-002B`) pending specification.
- **Phase 02 (System Architecture):** Provisional modular monolithic architecture complete (`TIS-003`).
- **Phase 03 (Project Initialization & Backend Foundation):** **Completed & Verified (`TIS-004`)** — Maven Spring Boot `3.5.9` build, `GET /api/v1/health`, centralized `@RestControllerAdvice` exception foundation, SLF4J logging, and 7/7 passing tests.

---

## 5. Project Structure

```text
Tender Intelligence System/
├── pom.xml
├── README.md
├── .gitignore
├── src/
│   ├── main/
│   │   ├── java/com/tis/tenderintelligence/
│   │   │   ├── TenderIntelligenceApplication.java
│   │   │   ├── config/AppProperties.java
│   │   │   ├── dto/
│   │   │   │   ├── ErrorResponseDto.java
│   │   │   │   └── HealthResponseDto.java
│   │   │   ├── exception/
│   │   │   │   ├── ErrorCode.java
│   │   │   │   └── GlobalExceptionHandler.java
│   │   │   ├── health/HealthController.java
│   │   │   └── service/HealthService.java
│   │   └── resources/application.yml
│   └── test/java/com/tis/tenderintelligence/
│       ├── TenderIntelligenceApplicationTests.java
│       ├── exception/GlobalExceptionHandlerTest.java
│       └── health/HealthControllerTest.java
├── docs/
│   ├── architecture/      # System architecture, component design, data flow, API design, error handling
│   └── technical/         # Technology stack & testing strategy
├── project-management/    # Charter, requirements, workflows, I/O spec, acceptance criteria, roadmap, tracker, ADRs, risks, logbook
└── tests/                 # Phase-wise test plans & evidence (phase-01 .. phase-11)
```

---

## 6. Prerequisites

- **JDK 21+** (project compiles to Java 21 bytecode via `--release 21`)
- **Apache Maven 3.9+**

---

## 7. How to Run Locally

Build and run using Maven:

```powershell
mvn clean package
mvn spring-boot:run
```

Or run the packaged executable JAR directly:

```powershell
java -jar target/tender-intelligence-system-0.1.0-SNAPSHOT.jar
```

Optional environment overrides (defaults shown):
- `SERVER_PORT=8080`
- `TIS_APP_NAME=tender-intelligence-system`
- `LOG_LEVEL_ROOT=INFO`
- `LOG_LEVEL_APP=INFO`

---

## 8. How to Execute Tests

Run the full automated JUnit 5 / Mockito / MockMvc test suite:

```powershell
mvn clean test
```

Build and package after running tests:

```powershell
mvn clean package
```

---

## 9. Health Endpoint Example

**Request:**
```http
GET http://localhost:8080/api/v1/health
```

**Response (`200 OK`, `application/json`):**
```json
{
  "status": "UP",
  "application": "tender-intelligence-system",
  "timestamp": "2026-12-06T04:11:14.343637100Z"
}
```

---

## 10. Upcoming Development Phases

- **Phase 04:** Document Upload and Validation (`MultipartFile`, magic-byte checks, isolated temp storage)
- **Phase 05:** Document Parsing (PDFBox, Apache POI, Tesseract OCR)
- **Phase 06:** Text and Unit Normalization
- **Phase 07:** Pump Technical Requirement Extraction
- **Phase 08:** Bidding Condition Extraction
- **Phase 09:** Structured JSON Generation (Challenge 2 schema lock)
- **Phase 10:** End-to-End System Integration
- **Phase 11:** Testing & Quality Assurance
- **Phase 12:** Final Documentation & Release

---

## Key Project Documentation

- [Project Charter](project-management/PROJECT_CHARTER.md)
- [Requirements Specification](project-management/REQUIREMENTS.md)
- [User Workflows](project-management/USER_WORKFLOWS.md)
- [Input & Output Specification](project-management/INPUT_OUTPUT_SPECIFICATION.md)
- [Acceptance Criteria](project-management/ACCEPTANCE_CRITERIA.md)
- [Development Roadmap](project-management/DEVELOPMENT_ROADMAP.md)
- [Task Tracker](project-management/TASK_TRACKER.md)
- [Development Logbook](project-management/DEVELOPMENT_LOGBOOK.md)
- [Decision Log](project-management/DECISION_LOG.md)
- [Risk Register](project-management/RISK_REGISTER.md)
- [Release Checklist](project-management/RELEASE_CHECKLIST.md)
- [System Architecture](docs/architecture/SYSTEM_ARCHITECTURE.md)
- [Component Design](docs/architecture/COMPONENT_DESIGN.md)
- [Data Flow](docs/architecture/DATA_FLOW.md)
- [API Design (Provisional)](docs/architecture/API_DESIGN.md)
- [Error Handling Architecture](docs/architecture/ERROR_HANDLING.md)
- [Technology Stack](docs/technical/TECHNOLOGY_STACK.md)
- [Testing Strategy](docs/technical/TESTING_STRATEGY.md)
