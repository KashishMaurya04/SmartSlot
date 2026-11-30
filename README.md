# SmartSlot

**Explainable Academic Scheduling Engine**

SmartSlot is a Java 21 desktop application **under development** for explainable academic timetable scheduling. Planned capabilities include generating timetables under hard constraints, explaining conflicts in plain language, and recommending ranked repairs. Its intelligence will come from constraint satisfaction, heuristics, and optimization — not machine learning or LLMs.

Phase 1 delivers the project foundation and a smoke-test window only. Scheduling features are not implemented yet.

## Problem

Manual timetable preparation must simultaneously respect faculty availability and qualifications, rooms/labs, batches, weekly teaching loads, and institutional preferences. Conflicts are common and often poorly explained.

## Key Features

### Implemented (Phase 1)

- Maven project foundation (Java 21)
- FlatLaf startup smoke-test window
- Environment-based configuration contract
- Project documentation and Cursor rules
- Initial unit tests for configuration

### Planned

- Administrator authentication and dashboard
- Academic master-data management
- Greedy timetable generation (P0)
- Conflict explanation and ranked repairs (P0)
- Quality scoring (P0)
- Backtracking, parallel comparison, substitutes, CSV (P1)
- Optional Simulated Annealing and versioning (P2)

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
├── database/            # Future SQL scripts
├── src/main/java/...    # Application source
├── src/test/java/...    # Unit tests
├── pom.xml
└── README.md
```

## Prerequisites

- Windows 11
- Java 21 (`JAVA_HOME` set)
- Maven 3.9+ (3.10.2 verified)
- MySQL 26.10 running locally (DB provisioning in Phase 2)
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

## Run (foundation window)

Recommended (resolves runtime dependencies via Maven):

```powershell
mvn exec:java
```

The packaged artifact `target/smartslot-0.1.0-SNAPSHOT.jar` is a **thin JAR** (Main-Class only). It does **not** embed FlatLaf, SLF4J, or MySQL Connector/J. Do not expect `java -jar` to work without an explicit classpath. Fat/shaded packaging is deferred to a later phase.

## Configuration

Set environment variables privately (see `.env.example`):

- `SMARTSLOT_DB_URL` — default targets `jdbc:mysql://127.0.0.1:3306/smartslot_db?...`
- `SMARTSLOT_DB_USER` — default `smartslot_app`
- `SMARTSLOT_DB_PASSWORD` — required only when opening JDBC connections

Application startup does **not** open a JDBC connection. A `.env` file is **not** auto-loaded by Java. Do not disable TLS or enable `allowPublicKeyRetrieval` merely to bypass errors. Never paste the password into chat.

Optional probes (after env is configured). Quote the `-D` property in PowerShell:

```powershell
mvn -q exec:java "-Dexec.mainClass=com.smartslot.tools.CompositeForeignKeyDiagnostic"
```

Read-only smoke:

```powershell
mvn -q exec:java "-Dexec.mainClass=com.smartslot.tools.ReadOnlyJdbcSmokeProbe"
```

Live database integration tests (Failsafe; requires env credentials; fails if missing):

```powershell
mvn -Pdb-it verify
```

Normal offline verify (no MySQL required):

```powershell
mvn clean verify
```

Normal Swing launch remains:

```powershell
mvn exec:java
```

## Current Status

**Phase 2 is formally closed (2026-12-01).** Operator live verification: **63/63** tests passed (`mvn -Pdb-it verify`); post-IT smoke **687/687** (`SMOKE_OK`). ADR-025 accepted as temporary MCA composite-FK mitigation. Phase 3 is not started and requires separate authorization.

## Roadmap

See [`docs/DEVELOPMENT_ROADMAP.md`](docs/DEVELOPMENT_ROADMAP.md).

## Documentation

| Document | Description |
|---|---|
| [PROJECT_SPECIFICATION.md](docs/PROJECT_SPECIFICATION.md) | Vision and scope |
| [SRS.md](docs/SRS.md) | Requirements |
| [ARCHITECTURE.md](docs/ARCHITECTURE.md) | Architecture |
| [DATABASE_DESIGN.md](docs/DATABASE_DESIGN.md) | DB blueprint |
| [ACADEMIC_SAMPLE_DATA_DESIGN.md](docs/ACADEMIC_SAMPLE_DATA_DESIGN.md) | Fictional Stage 2D dataset design |
| [SCHEDULING_FEASIBILITY_REPORT.md](docs/SCHEDULING_FEASIBILITY_REPORT.md) | Constructive weekly feasibility evidence |
| [STAGE_2D_FINAL_ACCEPTANCE_REPORT.md](docs/STAGE_2D_FINAL_ACCEPTANCE_REPORT.md) | Stage 2D closure and committed dataset evidence |
| [STAGE_2G_INTEGRATION_TEST_REPORT.md](docs/STAGE_2G_INTEGRATION_TEST_REPORT.md) | Live JDBC/DAO/constraint IT architecture |
| [PHASE_2_FINAL_ACCEPTANCE_REPORT.md](docs/PHASE_2_FINAL_ACCEPTANCE_REPORT.md) | Phase 2 acceptance package |
| [CONFLICT_TEST_SCENARIOS.md](docs/CONFLICT_TEST_SCENARIOS.md) | Development-only future conflict fixtures |
| [ALGORITHM_DESIGN.md](docs/ALGORITHM_DESIGN.md) | Scheduling design |
| [UI_UX_DESIGN.md](docs/UI_UX_DESIGN.md) | UI guidelines |
| [TESTING_STRATEGY.md](docs/TESTING_STRATEGY.md) | Testing |
| [SECURITY_GUIDELINES.md](docs/SECURITY_GUIDELINES.md) | Security |
| [PROJECT_STATUS.md](docs/PROJECT_STATUS.md) | Live status |

## Known Limitations

- No login/dashboard yet
- Scheduling engine not implemented yet
- Foundation GUI startup verified; clean shutdown not separately verified
- Packaged JAR is thin (use `mvn exec:java` for launch)
- Composite self-FK limitation reproduced (`FK_DIAGNOSTIC_RESULT=ACCEPTED`); DAO parent consistency does not cover direct SQL (ADR-025 temporary mitigation)
- Ancestry-cycle validation and academic-term immutability required before user-facing timetable versioning
- Offline feasibility witness is not production scheduler proof
- Scheduling algorithms and auth UI are not implemented yet

## UNRELATED_COHOSTED_APP Notice

SmartSlot shares only the local MySQL server host potentially. It uses a dedicated database/account plan and must never modify UNRELATED_COHOSTED_APP.
