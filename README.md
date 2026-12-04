# SmartSlot

**Explainable Academic Scheduling Engine**

SmartSlot is a Java 21 desktop application for explainable academic timetable scheduling. Planned capabilities include generating timetables under hard constraints, explaining conflicts in plain language, and recommending ranked repairs. Its intelligence comes from constraint satisfaction, heuristics, and optimization — not machine learning or LLMs.

## Problem

Manual timetable preparation must simultaneously respect faculty availability and qualifications, rooms/labs, batches, weekly teaching loads, and institutional preferences. Conflicts are common and often poorly explained.

## Key Features

### Implemented (Phases 1–3)

- Maven project foundation (Java 21) and FlatLaf desktop UI
- MySQL schema (16 tables), JDBC DAOs, transactions, and seed baseline
- PBKDF2 administrator authentication and session management
- Explicit first-admin bootstrap (`AdminBootstrap`)
- Authenticated application shell, dashboard with live KPIs, weekly demand chart
- Environment-based configuration; unit and live integration tests

### Implemented (Phase 4 — accepted, commit `43a9cbc`)

- Academic terms, departments, faculty, subjects, batches, rooms, time slots
- Faculty–subject qualifications and weekly availability matrix
- Teaching requirements (mandatory or flexible faculty) and scheduling-readiness checks
- Workspace initialization fix (`AvailabilityManagementPanel` blueprint/`JTable` order)

### Implemented (Phase 5 — officially closed 2026-12-04)

- Greedy and bounded backtracking timetable generation with independent validation
- Conflict explanations, quality scoring (0–100), explicit algorithm comparison selection
- Timetable preview (batch/faculty/classroom/laboratory), saved timetable retrieval
- Duplicate-draft prevention (canonical content fingerprint); cancelled/timeout-safe background solve
- Explicit DRAFT persistence only (preview never writes); expired-term demonstration policy
- FlatLaf 3.8-compatible per-component button styles; content-adaptive management tables and Conflict Analysis
- Managed integration testing with demonstration baseline preservation (883; drafts 184/185/212)

### Planned (Phase 6+)

- Operational activation, ranked repairs, substitutes, parallel comparison, Simulated Annealing

## Technology Stack

| Area | Choice |
|---|---|
| Language | Java 21 LTS |
| UI | Swing + FlatLaf |
| Database | MySQL + JDBC |
| Build | Apache Maven |
| Test | JUnit 5 |
| Logging | SLF4J + slf4j-simple |

## Architecture Summary

Layered modular monolith: UI → Controllers → Services → (DAO JDBC + independent Scheduler). The scheduler must not depend on Swing or JDBC. Details: [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md).

## Project Structure

```text
SmartSlot/
├── .cursor/rules/       # Permanent agent rules
├── docs/                # Specifications and design
├── database/            # Migrations, seeds, provisioning
├── src/main/java/...    # Application source
├── src/test/java/...    # Unit and integration tests
├── pom.xml
└── README.md
```

## Prerequisites

- Windows 11
- Java 21 (`JAVA_HOME` set)
- Maven 3.9+ (3.10.2 verified)
- MySQL 26.10 running locally with `smartslot_db` / `smartslot_app`
- Git (repository root must be this folder)

## Build

```powershell
cd <SmartSlot-repo-root>
mvn clean verify
```

## Test

```powershell
mvn test
```

Live database integration tests (Failsafe; requires env credentials; fails if missing):

```powershell
mvn -Pdb-it verify
```

## Run

Recommended desktop launch (Maven resolves dependencies; process exits when the window is closed via SmartSlot shutdown):

```powershell
mvn -q exec:java
```

Closing the login or shell window runs an idempotent application shutdown (cancel UI workers, clear session, dispose frames, then `System.exit`). Prefer closing the app from its window rather than interrupting Maven.

`mvn exec:java` returns from `main` while the EDT keeps running, so Maven waits on non-daemon Swing/SwingWorker threads until shutdown. That wait is expected for this plugin mode — not evidence of a leaked connection pool (SmartSlot uses `MysqlDataSource` without a pool). Stopping the Maven/batch job with Ctrl+C is a **terminal interrupt**, distinct from GUI-driven `ApplicationLifecycle.shutdown`.

The packaged artifact `target/smartslot-0.1.0-SNAPSHOT.jar` is a **thin JAR** (Main-Class only). It does **not** embed FlatLaf, SLF4J, or MySQL Connector/J. Fat/shaded packaging is deferred.

## Configuration

Set environment variables privately (see `.env.example`):

- `SMARTSLOT_DB_URL` — default targets `jdbc:mysql://127.0.0.1:3306/smartslot_db?...`
- `SMARTSLOT_DB_USER` — default `smartslot_app`
- `SMARTSLOT_DB_PASSWORD` — required for JDBC

A `.env` file is **not** auto-loaded by Java. Do not disable TLS or enable `allowPublicKeyRetrieval` merely to bypass errors. Never paste the password into chat.

### Administrator bootstrap (first account only)

Do **not** re-run after the administrator exists:

```powershell
mvn -q exec:java "-Dexec.mainClass=com.smartslot.tools.AdminBootstrap"
```

See [`docs/ADMIN_BOOTSTRAP_GUIDE.md`](docs/ADMIN_BOOTSTRAP_GUIDE.md).

### Read-only smoke

```powershell
# Phase 2 historical baseline (687 / users=0) — only if no admin exists
mvn -q exec:java "-Dexec.mainClass=com.smartslot.tools.ReadOnlyJdbcSmokeProbe" "-Dsmartslot.smoke.mode=phase2"

# Phase 3 current baseline (688 / users=1)
mvn -q exec:java "-Dexec.mainClass=com.smartslot.tools.ReadOnlyJdbcSmokeProbe" "-Dsmartslot.smoke.mode=phase3-admin"
```

## Current Status

**Phase 2** formally closed (2026-12-01; baseline **687**).
**Phase 3** formally closed (2026-12-02; baseline **688** / users=1; 121/121 tests ×2).
**Phase 4** formally accepted (commit `43a9cbc`).
**Phase 5** officially closed (2026-12-04): operator managed IT **257/257** on baseline **883**; final offline **227/227**; dynamic layout GUI accepted — see [`docs/PHASE_5_FINAL_ENGINEERING_CLOSURE_REPORT.md`](docs/PHASE_5_FINAL_ENGINEERING_CLOSURE_REPORT.md). Phase 6 not started.


## Roadmap

See [`docs/DEVELOPMENT_ROADMAP.md`](docs/DEVELOPMENT_ROADMAP.md).

## Documentation

| Document | Description |
|---|---|
| [PROJECT_SPECIFICATION.md](docs/PROJECT_SPECIFICATION.md) | Vision and scope |
| [SRS.md](docs/SRS.md) | Requirements |
| [ARCHITECTURE.md](docs/ARCHITECTURE.md) | Architecture |
| [DATABASE_DESIGN.md](docs/DATABASE_DESIGN.md) | DB blueprint |
| [PHASE_2_FINAL_ACCEPTANCE_REPORT.md](docs/PHASE_2_FINAL_ACCEPTANCE_REPORT.md) | Phase 2 acceptance |
| [PHASE_3_FINAL_ACCEPTANCE_REPORT.md](docs/PHASE_3_FINAL_ACCEPTANCE_REPORT.md) | Phase 3 acceptance |
| [PHASE_4_FINAL_CLOSURE_REPORT.md](docs/PHASE_4_FINAL_CLOSURE_REPORT.md) | Phase 4 closure |
| [PHASE_5_FINAL_ENGINEERING_CLOSURE_REPORT.md](docs/PHASE_5_FINAL_ENGINEERING_CLOSURE_REPORT.md) | Phase 5 closure / FlatLaf fix |
| [PHASE_6_HANDOVER.md](docs/PHASE_6_HANDOVER.md) | Phase 6 handoff (do not start until authorized) |
| [ADMIN_BOOTSTRAP_GUIDE.md](docs/ADMIN_BOOTSTRAP_GUIDE.md) | First-admin bootstrap |
| [UI_UX_DESIGN.md](docs/UI_UX_DESIGN.md) | UI guidelines |
| [TESTING_STRATEGY.md](docs/TESTING_STRATEGY.md) | Testing |
| [SECURITY_GUIDELINES.md](docs/SECURITY_GUIDELINES.md) | Security |
| [PROJECT_STATUS.md](docs/PROJECT_STATUS.md) | Live status |

## Known Limitations

- Phase 6+ activation / ranked repair / substitutes / parallel comparison / Simulated Annealing not started
- Packaged JAR is thin (use `mvn exec:java`); Maven Ctrl+C ≠ GUI lifecycle shutdown
- Login throttle is process-local only
- Composite self-FK limitation (`FK_DIAGNOSTIC_RESULT=ACCEPTED`); DAO parent consistency does not cover direct SQL (**ADR-025** temporary mitigation)
- Ancestry-cycle validation and academic-term immutability required before user-facing timetable versioning
- Application-level duplicate-draft protection does not stop raw SQL inserts
- Deferred polish: `PasswordFieldPanel` still uses deprecated `JPasswordField.getText()` for caret length after show/hide
- Failsafe may warn that `smartslot.it.dataset*` system properties are set twice (CLI `-D` plus pom `systemPropertyVariables` forwarding); harmless; do not change IT infrastructure unless needed


## UNRELATED_COHOSTED_APP Notice

SmartSlot shares only the local MySQL server host potentially. It uses a dedicated database/account and must never modify UNRELATED_COHOSTED_APP.
