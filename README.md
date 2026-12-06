# Tender Intelligence System (TIS)

A modular monolithic document intelligence backend for pump manufacturers, built to extract pump-specific technical requirements and bidding conditions from industrial tender documents into structured JSON.

> [!NOTE]
> **Current Status:** Phase 02 — System Architecture (`AWAITING_USER_REVIEW`; provisional architecture complete while official Challenge 2 API/JSON contract freeze remains pending).  
> The official **Analyzer Technologies Challenge 2** specification is the source of truth for exact schemas, formats, and evaluation criteria and is currently **awaiting review**. Business code (`pom.xml` and `src/`) will be initialized in **Phase 03** after Phase 02 review and explicit authorization.

---

## 1. Planned Capabilities

- **Supported Document Formats (Baseline):**
  - Text-based PDF documents (`.pdf` via Apache PDFBox)
  - Excel spreadsheets (`.xlsx`, `.xls` via Apache POI)
  - Scanned PDF documents (via Tesseract OCR)
  - Additional formats if specified in the official Challenge 2 brief
- **Pump Technical Extraction:** Pump type, flow rate, head, pressure, motor power, material specifications, operating conditions, and other tender parameters per pump.
- **Bidding Condition Extraction:** Eligibility, financial criteria, previous experience, certifications, submission deadlines, technical qualifications, and mandatory documentation.
- **Structured JSON Output:** Validated JSON output preserving source references and explicitly handling missing/ambiguous values.

---

## 2. Planned Technology Stack

- **Backend:** Java 21, Spring Boot 3, Maven, REST APIs
- **Parsing / OCR:** Apache PDFBox, Apache POI, Tesseract OCR
- **Data / Validation:** Jackson, Jakarta Validation
- **Testing:** JUnit 5, Mockito, Spring Boot Test

See [Technology Stack](docs/technical/TECHNOLOGY_STACK.md) for full details.

---

## 3. Repository Structure

```text
Tender Intelligence System/
├── project-management/    # Charter, requirements, roadmap, tracker, logbook, ADRs, risks, release checklist
├── docs/
│   ├── architecture/      # System architecture, component design, data flow, API design
│   └── technical/         # Technology stack & testing strategy
├── tests/                 # Phase-wise test plans & verification evidence (phase-01 .. phase-11)
├── README.md
└── .gitignore
```

*(Note: `pom.xml` and `src/` (`src/main/java/com/tis/tenderintelligence/...` and `src/test/java/...`) will be added in Phase 03 upon authorization.)*

---

## 4. Key Project Documentation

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
