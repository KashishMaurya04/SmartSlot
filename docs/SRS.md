# SmartSlot — Software Requirements Specification (SRS)

## 1. Introduction

### 1.1 Purpose

This SRS defines functional and non-functional requirements for SmartSlot, an explainable academic timetable scheduling desktop application.

### 1.2 Scope

SmartSlot supports administrator login, academic master-data management, automatic timetable generation, conflict explanation, ranked repair suggestions, quality evaluation, and later substitute finding and algorithm comparison. It runs locally on Windows with MySQL.

### 1.3 Definitions and Abbreviations

| Term | Definition |
|---|---|
| Hard constraint | Rule that must hold for a feasible timetable |
| Soft constraint | Preference contributing to quality score |
| Teaching requirement | Planned subject allocation needing scheduling |
| Session group | Identifier linking consecutive periods of one lab/session |
| CSP | Constraint Satisfaction Problem |
| DAO | Data Access Object |
| FR / NFR | Functional / Non-Functional Requirement |

### 1.4 References

- `PROJECT_SPECIFICATION.md`
- `ARCHITECTURE.md`
- `DATABASE_DESIGN.md`
- `ALGORITHM_DESIGN.md`

## 2. Overall Description

### 2.1 Product Perspective

Standalone Java Swing modular monolith with local MySQL persistence and an independent in-process scheduling engine.

### 2.2 User Characteristics

Primary user: academic administrator familiar with departments, faculty, rooms, and batches. Intermediate computer literacy assumed.

### 2.3 Operating Environment

- Windows 11 x64
- Java 21
- MySQL 26.10 on `127.0.0.1:3306`
- Cursor / Maven toolchain

### 2.4 Constraints

- Approved stack only (no Spring/web SPA unless approved)
- Individual developer timeline 3–4 weeks
- Must not interfere with UNRELATED_COHOSTED_APP databases
- Runtime DB account is least privilege

### 2.5 Assumptions and Dependencies

- MySQL remains available locally
- Administrator credentials exist in `smartslot_db.users`
- Time slots uniquely encode day + period
- Single active institution dataset in MVP

## 3. Functional Requirements

### 3.1 Authentication

| ID | Requirement | Priority |
|---|---|---|
| FR-AUTH-001 | System shall authenticate administrators using username and password | P0 |
| FR-AUTH-002 | System shall store passwords using approved salted hashing (PBKDF2-HMAC-SHA256 or Argon2id) | P0 |
| FR-AUTH-003 | System shall maintain an application session until logout or expiry | P0 |
| FR-AUTH-004 | System shall provide logout that clears session state | P0 |
| FR-AUTH-005 | System shall deny access to protected screens when unauthenticated | P0 |

### 3.2 Academic Master Data

| ID | Requirement | Priority |
|---|---|---|
| FR-DEP-001 | Administrator can create/update/deactivate departments | P0 |
| FR-FAC-001 | Administrator can manage faculty profiles and department membership | P0 |
| FR-FAC-002 | Administrator can map faculty to qualified subjects | P0 |
| FR-FAC-003 | Administrator can define faculty availability by time slot | P0 |
| FR-SUB-001 | Administrator can manage subjects and attributes (lecture/lab, periods) | P0 |
| FR-BAT-001 | Administrator can manage student batches and size | P0 |
| FR-ROM-001 | Administrator can manage rooms (type, capacity) | P0 |
| FR-TS-001 | Administrator can manage weekly time slots (day, period, bounds) | P0 |
| FR-TR-001 | Administrator can define teaching requirements (batch, subject, periods/week, room needs) | P0 |

### 3.3 Scheduling

| ID | Requirement | Priority |
|---|---|---|
| FR-SCH-001 | System shall generate timetables using a deterministic greedy algorithm | P0 |
| FR-SCH-002 | Generated accepted entries shall satisfy all configured hard constraints | P0 |
| FR-SCH-003 | System shall support multi-period laboratory sessions as consecutive slots | P0 |
| FR-SCH-004 | System shall persist generated timetable headers and entries | P0 |
| FR-SCH-005 | System shall display timetable views by faculty, room, and batch | P0 |
| FR-SCH-006 | System shall provide bounded backtracking generation | P1 |
| FR-SCH-007 | System shall compare algorithms in parallel with timing and quality metrics | P1 |

### 3.4 Explainability and Repairs

| ID | Requirement | Priority |
|---|---|---|
| FR-EXP-001 | System shall detect conflicts and identify violated constraints | P0 |
| FR-EXP-002 | System shall produce human-readable explanations tied to evidence | P0 |
| FR-EXP-003 | System shall distinguish hard vs soft violations | P0 |
| FR-EXP-004 | System shall explain unscheduled teaching requirements | P0 |
| FR-REP-001 | System shall suggest alternative slots/rooms/faculty where permitted | P0 |
| FR-REP-002 | Suggestions shall be ranked by documented scoring rules | P0 |
| FR-REP-003 | Suggestions that violate hard constraints shall not be marked valid | P0 |

### 3.5 Quality and Substitutes

| ID | Requirement | Priority |
|---|---|---|
| FR-QTY-001 | System shall compute a 0–100 quality score from documented components | P0 |
| FR-QTY-002 | Feasibility shall be reported separately from soft quality | P0 |
| FR-SUBS-001 | System shall recommend qualified available substitutes for leave | P1 |
| FR-SUBS-002 | Unavailable or unqualified faculty shall not be recommended as valid | P1 |

### 3.6 Import/Export and Leave (P1)

| ID | Requirement | Priority |
|---|---|---|
| FR-CSV-001 | System shall support CSV import/export for approved entities | P1 |
| FR-LEV-001 | System shall record faculty leaves impacting availability | P1 |
| FR-PRT-001 | System shall provide a printable timetable view | P1 |

## 4. Non-Functional Requirements

| ID | Requirement |
|---|---|
| NFR-SEC-001 | No plaintext passwords in DB, logs, source, or Git |
| NFR-SEC-002 | JDBC uses prepared statements for parameterized queries |
| NFR-SEC-003 | Application uses dedicated DB user, never root/local_mysql_admin at runtime |
| NFR-PERF-001 | UI remains responsive; long solves run off EDT with cancel support |
| NFR-PERF-002 | Greedy generation for demo datasets completes within interactive limits (target ≤ 30s for seed size) |
| NFR-REL-001 | Multi-step writes use transactions with rollback on failure |
| NFR-USAB-001 | Conflict messages are understandable without algorithm jargon overload |
| NFR-MAINT-001 | Layers respect dependency rules documented in ARCHITECTURE.md |
| NFR-PORT-001 | Builds and tests with Java 21 and Maven 3.9+ |
| NFR-TEST-001 | Business logic has automated unit tests; DB tests isolate to smartslot_db |

## 5. Business Rules

- BR-1: A faculty member cannot teach two sessions in the same timetable time slot.
- BR-2: A batch cannot attend two sessions in the same timetable time slot.
- BR-3: A room cannot host two sessions in the same timetable time slot.
- BR-4: Faculty must be available and qualified for assigned subjects.
- BR-5: Room type/capacity must match requirement and batch size.
- BR-6: Lab sessions occupy required consecutive periods without crossing day/break boundaries.
- BR-7: Soft preferences never override hard feasibility.

## 6. External Interfaces

- GUI: Swing + FlatLaf desktop windows
- DB: MySQL via JDBC
- Files: CSV (P1)
- No external cloud APIs in MVP

## 7. Data Requirements

See `DATABASE_DESIGN.md` for entities, keys, and integrity rules. Database name `smartslot_db`, charset `utf8mb4`.

## 8. Security Requirements

See `SECURITY_GUIDELINES.md`. Environment variables for DB credentials; hashed auth credentials; least privilege.

## 9. Acceptance Criteria

- Traceable FR IDs implemented per phase roadmap
- Hard-constraint validity enforced for accepted solutions
- Automated tests for config/domain/scheduling logic as features land
- No UNRELATED_COHOSTED_APP impact

## 10. Requirements Traceability Matrix (Initial)

| Requirement | Module | Planned tests |
|---|---|---|
| FR-AUTH-001..005 | service/auth, ui login | Auth unit + UI acceptance |
| FR-FAC-001..003 | service/faculty, dao | CRUD + validation tests |
| FR-SCH-001..005 | scheduler.algorithm, service | Constraint + greedy tests |
| FR-EXP-001..004 | scheduler.explanation | Explanation mapping tests |
| FR-REP-001..003 | scheduler.repair | Repair validity tests |
| FR-QTY-001..002 | scheduler.scoring | Scoring component tests |
| NFR-SEC-001..003 | config, security utils | Secret scanning / hashing tests |
| NFR-PERF-001 | ui + concurrent | Manual + worker cancel tests |
