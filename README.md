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

Set environment variables (see `.env.example`):

- `SMARTSLOT_DB_URL`
- `SMARTSLOT_DB_USER`
- `SMARTSLOT_DB_PASSWORD`

Phase 1 does **not** open a JDBC connection at startup. A `.env` file is not auto-loaded by Java unless a loader is added later.

## Current Status

Phase 1 / 1.1 / 1.2 foundation is complete: documentation, Maven build, GUI startup verification, approved 16-table database blueprint, and initial local Git commit. Application shutdown verification remains optional. Phase 2 database engineering requires explicit approval.

## Roadmap

See [`docs/DEVELOPMENT_ROADMAP.md`](docs/DEVELOPMENT_ROADMAP.md).

## Documentation

| Document | Description |
|---|---|
| [PROJECT_SPECIFICATION.md](docs/PROJECT_SPECIFICATION.md) | Vision and scope |
| [SRS.md](docs/SRS.md) | Requirements |
| [ARCHITECTURE.md](docs/ARCHITECTURE.md) | Architecture |
| [DATABASE_DESIGN.md](docs/DATABASE_DESIGN.md) | DB blueprint |
| [ALGORITHM_DESIGN.md](docs/ALGORITHM_DESIGN.md) | Scheduling design |
| [UI_UX_DESIGN.md](docs/UI_UX_DESIGN.md) | UI guidelines |
| [TESTING_STRATEGY.md](docs/TESTING_STRATEGY.md) | Testing |
| [SECURITY_GUIDELINES.md](docs/SECURITY_GUIDELINES.md) | Security |
| [PROJECT_STATUS.md](docs/PROJECT_STATUS.md) | Live status |

## Known Limitations

- No database schema deployed yet
- No login/dashboard yet
- Scheduling engine not implemented yet
- Foundation GUI startup verified; clean shutdown not separately verified
- Packaged JAR is thin (use `mvn exec:java` for launch)

## UNRELATED_COHOSTED_APP Notice

SmartSlot shares only the local MySQL server host potentially. It uses a dedicated database/account plan and must never modify UNRELATED_COHOSTED_APP.
