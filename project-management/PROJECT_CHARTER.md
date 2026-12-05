# Project Charter: Tender Intelligence System (TIS)

**Project Name:** Tender Intelligence System (TIS)  
**Version:** 0.1.0 (Initialization / Pre-Specification)  
**Date:** 2026-12-06  
**Status:** Phase 01 — Requirement Analysis (Awaiting Official Specification)

---

## 1. Executive Summary

The **Tender Intelligence System (TIS)** is a document intelligence backend application designed for pump manufacturers. Its primary purpose is to ingest heterogeneous industrial tender documents, extract pump-specific technical specifications and commercial/legal bidding conditions, and emit validated, structured JSON outputs.

This project is developed against the **Analyzer Technologies Challenge 2** specification as the single source of truth. Until the official specification document is added to the repository and reviewed, all implementation-specific schemas, field definitions, and evaluation rules remain marked as **Awaiting Specification Review**.

---

## 2. Project Objectives

1. **Multi-Format Document Ingestion:** Process tender files across text-based PDFs, Excel spreadsheets (`.xlsx`, `.xls`), scanned PDFs (via OCR), and any additional formats mandated by the official challenge brief.
2. **Pump Technical Requirement Extraction:** Identify and extract per-pump engineering parameters including pump type, flow rate, head, pressure, motor power, material specifications, operating conditions, and other tender-specific technical fields.
3. **Bidding Condition Extraction:** Identify and categorize commercial, legal, and procedural bidding requirements, including eligibility, financial criteria, prior experience, certifications, submission deadlines, technical qualifications, and mandatory documentation.
4. **Structured JSON Output:** Transform extracted data into validated, schema-compliant JSON while preserving traceability (source references) and explicitly handling missing or ambiguous values.
5. **Engineering Discipline:** Deliver a modular monolithic Java 21 / Spring Boot 3 application with comprehensive unit, integration, API, functional, and negative test coverage, full traceability in task tracking and decision logs, and clean Git milestones.

---

## 3. Scope

### 3.1 In Scope (High-Level)
- Project governance, requirements engineering, and modular architecture design.
- Spring Boot 3 / Java 21 REST API backend structured as a modular monolith (`com.tis.tenderintelligence`).
- Document upload, validation, temporary file management, and security controls.
- Document parsing adapters for PDF (Apache PDFBox), Excel (Apache POI), and scanned PDFs (Tesseract OCR).
- Text normalization, technical requirement extraction, and bidding condition extraction.
- Structured JSON serialization and Jakarta Validation.
- Automated testing (JUnit 5, Mockito, Spring Boot Test) and phase-level verification evidence.

### 3.2 Out of Scope (Unless Required by Official Specification)
- Unnecessary distributed infrastructure (microservices, Kafka, Redis, Kubernetes).
- Frontend web UI (unless explicitly mandated by the official Challenge 2 specification).
- Arbitrary schema invention or unverified assumptions about official evaluation inputs/outputs.

---

## 4. Constraints and Principles

- **Source of Truth:** The official Analyzer Technologies Challenge 2 specification governs all exact input formats, JSON schemas, field names, and scoring/evaluation criteria.
- **No Premature Implementation:** Business logic and Phase 03 (Spring Boot initialization) must not start until requirements and architecture are established and explicitly authorized.
- **Evidence-Based Progress:** Tasks cannot be marked `VERIFIED` without executed, passing verification or tests; test results must never be fabricated.
- **Security by Design:** Strict file validation, path traversal prevention, upload size limits, non-execution of uploaded content, controlled temporary storage, and avoidance of sensitive data logging.

---

## 5. Governance & Artifacts

| Artifact | Purpose | Location |
|---|---|---|
| Project Charter | Vision, objectives, scope, governance | `project-management/PROJECT_CHARTER.md` |
| Requirements | Functional, non-functional, input/output specs | `project-management/REQUIREMENTS.md` |
| Roadmap | 12-phase incremental delivery plan | `project-management/DEVELOPMENT_ROADMAP.md` |
| Task Tracker | Granular task status and dependencies | `project-management/TASK_TRACKER.md` |
| Development Logbook | Chronological engineering audit trail | `project-management/DEVELOPMENT_LOGBOOK.md` |
| Decision Log | Architectural and technical ADRs | `project-management/DECISION_LOG.md` |
| Risk Register | Technical, schedule, and spec risks | `project-management/RISK_REGISTER.md` |
| Release Checklist | Phase 12 verification and release gates | `project-management/RELEASE_CHECKLIST.md` |
