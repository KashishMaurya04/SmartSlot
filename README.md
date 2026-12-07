# SmartSlot — Explainable Academic Scheduling Engine

An intelligent Java-based academic scheduling and decision-support system.

SmartSlot helps academic administrators build, validate, explain, and refine weekly teaching timetables under hard resource constraints. Its intelligence comes from **constraint satisfaction, heuristics, and bounded search** — not machine learning or large language models.

---

## Problem statement

Manual timetable preparation must simultaneously respect faculty availability and qualifications, classroom and laboratory capacity, batch teaching loads, weekly period structure, and institutional preferences. When conflicts arise — double-booked rooms, overloaded faculty, unqualified assignments, or leave-driven gaps — the reasons are often opaque and repairs are ad hoc. Substitution planning and comparative evaluation of scheduling strategies are rarely supported by transparent tooling.

SmartSlot addresses these difficulties with automated generation, independent validation, explainable conflict analysis, ranked repair suggestions, leave/substitute analysis, and analytical reporting.

---

## Project objectives

- Automate constraint-aware timetable generation for academic demonstration datasets.
- Separate **hard constraints** (must never be violated) from **soft quality** preferences.
- Make conflicts and solver outcomes **explainable** in plain language.
- Support academic decision-making through comparison, what-if repair analysis, leave impact review, and structured reports.
- Keep the system inspectable for viva and portfolio review: layered Java architecture, JDBC persistence, and reproducible offline tests.

---

## Key features

### Operational (implemented and verified)

| Area | Capability |
|---|---|
| Security | Administrator authentication with PBKDF2-HMAC-SHA256; session handling; Windows DPAPI-protected local database credentials |
| Master data | Academic terms, departments, faculty, subjects, batches, rooms, time slots |
| Qualifications & availability | Faculty–subject qualifications; weekly availability matrix |
| Demand | Teaching requirement configuration and scheduling-readiness checks |
| Generation | **Greedy** timetable generation; **bounded Backtracking** timetable generation |
| Comparison | Side-by-side algorithm comparison with recorded metrics |
| Validation | Independent timetable validation (separate from the solver path) |
| Explainability | Conflict detection with human-readable explanations |
| Repairs | Ranked repair recommendations and **what-if** simulation (non-persisting by design) |
| Drafts | Saved draft timetable management with duplicate-draft protection |
| Leave | Faculty leave impact analysis against scheduled teaching |
| Substitutes | Substitute faculty recommendation ranking |
| Reports | Six analytical report types with CSV, PDF, and print support |
| Packaging | Shaded demonstration JAR and Windows PowerShell launcher |

### Simulation / demonstration policy (by design)

- Ranked repairs are **what-if only** — they do not persist timetable changes unless a future activation workflow is approved.
- Expired-term demonstration generation uses an explicit purpose flag; production activation of timetables is deferred.
- Operational substitute **persistence** has limited automated coverage; demonstration substitute analysis is available in the UI.
- Accepted complete demonstration drafts show **zero hard conflicts** for the verified dataset — this is a demonstration result, not a universal guarantee.

---

## Technology stack

Versions from `pom.xml` (artifact `com.smartslot:smartslot:0.1.0-SNAPSHOT`):

| Component | Version / note |
|---|---|
| Java | 21 LTS (`maven.compiler.release`) |
| UI | Java Swing + FlatLaf **3.8** |
| Database | MySQL (local server) via JDBC |
| JDBC driver | MySQL Connector/J **26.10.0** |
| Build | Apache Maven |
| Tests | JUnit Jupiter **5.14.5** |
| Logging | SLF4J API + slf4j-simple **2.0.17** |
| PDF | Apache PDFBox **3.0.3** (+ Commons Logging transitive) |
| Native bridge | JNA / JNA Platform **5.17.0** (Windows DPAPI) |
| Fonts | DejaVu Sans (embedded for PDF export) |
| VCS | Git |

---

## Java concepts demonstrated

Implemented across the codebase (not an exhaustive course checklist):

- **OOP** — layered packages, domain models, services, and DAO interfaces
- **Collections Framework** — scheduling snapshots, conflict sets, ranked candidates
- **Generics** — typed DAOs, DTOs, and scheduler result containers
- **Multithreading** — Swing EDT rules; `SwingWorker` / background solve with cancellation
- **Exception handling** — typed application exceptions; safe UI messaging
- **JDBC** — `DataSource`, prepared statements, try-with-resources, transactional service boundaries
- **Event handling** — Swing listeners and controller coordination
- **Recursion** — bounded backtracking search
- **Date/time API** — academic terms, leaves, and period scheduling
- **Cryptographic authentication** — PBKDF2-HMAC-SHA256 with unique salt and constant-time verify

---

## System architecture

SmartSlot is a **layered modular monolith**: Swing UI → Controllers → Services → (JDBC DAOs ∥ independent Scheduler) → MySQL `smartslot_db`.

```mermaid
flowchart TB
  subgraph Presentation
    UI[Swing UI + FlatLaf]
  end
  subgraph Application
    CTRL[Controllers]
    SVC[Services]
  end
  subgraph Engines
    SCH[Scheduling Engine]
    DAO[JDBC DAOs]
  end
  DB[(MySQL smartslot_db)]
  CFG[AppConfigResolver<br/>env / DPAPI]
  UI --> CTRL --> SVC
  SVC --> SCH
  SVC --> DAO --> DB
  CFG --> DAO
  CFG --> SVC
```

Dependency rules:

- `ui` must not execute SQL
- `dao` must not contain Swing
- `scheduler` must not depend on Swing or JDBC

Details: [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md), [`docs/SYSTEM_ARCHITECTURE_GUIDE.md`](docs/SYSTEM_ARCHITECTURE_GUIDE.md).

---

## Database architecture

Approved MVP schema **V001** defines **exactly 16** relational tables covering users, academic structure, availability, teaching requirements, timetables/entries, solver runs, leaves, and substitutions.

- ER diagram: [`docs/DATABASE_ERD.md`](docs/DATABASE_ERD.md)
- Data dictionary / normalization notes: see `docs/` database design documents
- Canonical DDL: `database/migrations/V001__initial_schema.sql`
- Runtime account: `'smartslot_app'@'localhost'` with DML-oriented grants (SELECT/INSERT/UPDATE/DELETE)

Schema migrations are **admin-only**. Do not re-apply destructive provisioning against an accepted demonstration database.

---

## Scheduling algorithms

| Algorithm | Role |
|---|---|
| **Greedy** | Fast constructive placement under hard constraints with soft-quality scoring |
| **Bounded Backtracking** | Depth-bounded search with rollback; may improve soft quality at higher runtime cost |

Shared capabilities:

- Hard vs soft constraint distinction
- Quality evaluation (0–100 scale; soft objectives)
- Independent post-solve validation and conflict diagnosis
- Explicit algorithm comparison with timing and quality metrics
- Timeout / cancellation support for long solves

SmartSlot does **not** claim machine learning, deep learning, or proven global optimality.

Algorithm notes: [`docs/ALGORITHM_EXPLANATION_GUIDE.md`](docs/ALGORITHM_EXPLANATION_GUIDE.md).

---

## Verified results (accepted demonstration evidence)

These figures describe the **accepted Phase 8 demonstration baseline**, not universal performance guarantees:

| Evidence | Accepted value |
|---|---|
| Required teaching sessions (complete solves) | **58** |
| Scheduled teaching periods (accepted drafts) | **63** |
| Hard conflicts in accepted complete demonstration timetables | **0** |
| Offline automated tests (Surefire) | **313** |
| Managed database integration tests (Failsafe) | **44** |
| Combined accepted tests | **357** |
| Relational tables | **16** |
| Analytical report types | **6** |
| Demonstration dataset row count | **883** |

Preferred package: `dist/SmartSlot-0.1.0-SNAPSHOT-phase82-final/`
JAR SHA-256: `776A5FCAC8BE9FC9C67AB2971D02B8AA134153EBE4F10D9209AFFB2D880419F6`

See [`docs/PHASE_8_FINAL_CLOSURE_REPORT.md`](docs/PHASE_8_FINAL_CLOSURE_REPORT.md) and [`docs/RELEASE_MANIFEST.md`](docs/RELEASE_MANIFEST.md).

---

## Installation and setup

Instructions for a **fresh clone** on Windows 10/11. Placeholders replace machine-specific paths. Do **not** run provisioning or `AdminBootstrap` against an already-accepted demonstration database.

### Prerequisites

- Java **21** LTS (`JAVA_HOME` recommended; `java -version`)
- Apache Maven **3.9+** (development builds)
- MySQL Server listening locally (commonly port `3306`)
- Git
- PowerShell 5.1+ (launcher scripts)

### Verify toolchain

```powershell
java -version
mvn -version
```

### Clone and enter the repository

```powershell
cd <path-to-SmartSlot>
```

### MySQL provisioning (new installation only)

1. Create database `smartslot_db` using a local MySQL **administrative** account (operator-managed; never embed admin credentials in the application).
2. Apply the approved schema: `database/migrations/V001__initial_schema.sql`.
3. Create runtime user `'smartslot_app'@'localhost'` with SELECT/INSERT/UPDATE/DELETE on `smartslot_db` only.
4. Load synthetic demonstration seeds under `database/seeds/` per the seed runbook — **only** for a new empty database.
5. Confirm connectivity as `smartslot_app` before launching the UI.

Detailed historical runbooks live under `database/provisioning/` (some scripts still contain machine-specific absolute paths; see portability notes below).

### Secure runtime configuration

Preferred desktop path:

1. Launch `.\Start-SmartSlot.ps1`
2. Open **Database settings** on first use
3. Enter JDBC URL for `smartslot_db`, user `smartslot_app`, and password
4. **Test connection** → **Save** (password protected with Windows DPAPI under `%LOCALAPPDATA%\SmartSlot`)

Optional development/CI override via environment variables (see `.env.example`):

- `SMARTSLOT_DB_URL`
- `SMARTSLOT_DB_USER`
- `SMARTSLOT_DB_PASSWORD`

If **any** `SMARTSLOT_DB_*` variable is present, environment mode wins; incomplete env does **not** fall back to the DPAPI store. A `.env` file is **not** auto-loaded by Java.

### Administrator bootstrap (new installation only)

Create the first administrator account **only** when `users` has no admin:

```powershell
mvn -q exec:java "-Dexec.mainClass=com.smartslot.tools.AdminBootstrap"
```

Do **not** re-run after an administrator exists. See [`docs/ADMIN_BOOTSTRAP_GUIDE.md`](docs/ADMIN_BOOTSTRAP_GUIDE.md).

### Build, test, and run

```powershell
# Offline verification (Surefire)
mvn clean verify

# Unit tests only
mvn test

# Desktop launcher (development tree)
.\Start-SmartSlot.ps1

# Packaged demonstration assemble (optional)
mvn -DskipTests package
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\Assemble-SmartSlotDistribution.ps1
cd .\dist\SmartSlot-0.1.0-SNAPSHOT
.\Start-SmartSlot.ps1
```

Managed live database integration tests (`mvn -Pdb-it verify`) require authorized credentials and a managed dataset policy. Prefer preserving historical Failsafe evidence rather than re-running casually against an accepted baseline.

### Troubleshooting (short)

| Symptom | Check |
|---|---|
| `java` not found | Install/configure Java 21; reopen the shell |
| Connection refused | Start MySQL; confirm port and JDBC URL |
| Access denied | Confirm `smartslot_app` grants; re-save Database settings |
| Login fails | Confirm admin credentials; do not re-bootstrap casually |
| Schema identity failure | Restore from an approved backup under separate authorization — do not point at unrelated databases |

Full guides: [`docs/INSTALLATION_AND_STARTUP_GUIDE.md`](docs/INSTALLATION_AND_STARTUP_GUIDE.md), [`docs/SMARTSLOT_STARTUP_AND_CONFIGURATION_GUIDE.md`](docs/SMARTSLOT_STARTUP_AND_CONFIGURATION_GUIDE.md), [`docs/DEMONSTRATION_FAILURE_RECOVERY_GUIDE.md`](docs/DEMONSTRATION_FAILURE_RECOVERY_GUIDE.md).

---

## Screenshots

Screenshot capture is **deferred until after the first public GitHub push**. No screenshot image files are published in this repository yet, and this README does not embed nonexistent images.

Capture checklist (for later): [`docs/SCREENSHOT_CAPTURE_CHECKLIST.md`](docs/SCREENSHOT_CAPTURE_CHECKLIST.md).

---

## Project structure

```text
SmartSlot/
├── database/                 # Migrations, seeds, provisioning, fixtures
├── docs/                     # Specifications, guides, phase reports
├── scripts/                  # Distribution assemble helpers
├── src/main/java/com/smartslot/
│   ├── app/                  # Entry point and lifecycle
│   ├── config/               # Configuration resolution
│   ├── controller/           # UI workflow coordination
│   ├── dao/                  # Persistence contracts + jdbc/
│   ├── model/ · dto/         # Domain and transfer types
│   ├── scheduler/            # Algorithms, constraints, scoring, repairs
│   ├── security/             # Password hashing / auth helpers
│   ├── service/              # Business rules
│   ├── ui/                   # Swing presentation
│   └── tools/                # Operator utilities (bootstrap, audit, backup)
├── src/main/resources/       # Fonts and resources
├── src/test/java/            # Unit and integration tests
├── Start-SmartSlot.ps1       # Development / packaged launcher
├── pom.xml
├── THIRD_PARTY_NOTICES.md
└── README.md
```

Local-only (gitignored): `target/`, `dist/`, `_evidence/`, `_backups/`, `.env`.

---

## Security

- Administrator passwords hashed with **PBKDF2-HMAC-SHA256** (unique salt, adequate iterations, constant-time verify)
- JDBC access via **prepared statements** and try-with-resources
- Runtime DB principal limited to **least-privilege** DML on `smartslot_db`
- Windows **DPAPI** protection for locally stored database passwords
- Secrets excluded from Git (`.env`, credential patterns, `_backups/`, `_evidence/`)

SmartSlot is an academic demonstration system. It is **not** production-certified and is **not** claimed to be free of all vulnerabilities. Manual Phase G1 audit findings and Phase G2 automated scanning status are documented separately.

---

## Known limitations and future scope

Deferred / limited by design:

- Production timetable **activation** workflow
- **Persistent** application of ranked repairs
- Advanced optimization (e.g., Simulated Annealing)
- Undo/redo and snapshot workflows
- Expanded role-based access beyond administrator
- Examination seating / exam scheduling
- Native installer (`jpackage`) and broader cross-platform packaging polish
- Composite self-FK diagnostic acceptance and related DAO/SQL edge cases (see architecture ADRs)

---

## Author and academic context

| Field | Value |
|---|---|
| Author | Kashish Maurya |
| Project type | Individual MCA academic desktop application |
| Domain | Explainable academic timetable scheduling |

No institutional endorsements, awards, or third-party affiliations are claimed in this README.

---

## Documentation and licensing

| Document | Description |
|---|---|
| [PROJECT_STATUS.md](docs/PROJECT_STATUS.md) | Live project status |
| [PHASE_8_FINAL_CLOSURE_REPORT.md](docs/PHASE_8_FINAL_CLOSURE_REPORT.md) | Phase 8 closure |
| [ARCHITECTURE.md](docs/ARCHITECTURE.md) | Architecture |
| [ALGORITHM_EXPLANATION_GUIDE.md](docs/ALGORITHM_EXPLANATION_GUIDE.md) | Algorithms |
| [SECURITY_GUIDELINES.md](docs/SECURITY_GUIDELINES.md) | Security guidelines |
| [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) | Verified third-party notices |
| [COPYRIGHT_AND_LICENSE_PROPOSAL.md](docs/COPYRIGHT_AND_LICENSE_PROPOSAL.md) | Proposed proprietary notice for public source publication (pending owner approval; not an OSS license) |
| [SCREENSHOT_CAPTURE_CHECKLIST.md](docs/SCREENSHOT_CAPTURE_CHECKLIST.md) | Screenshot capture plan |
| [GITHUB_REPOSITORY_CONFIGURATION.md](docs/GITHUB_REPOSITORY_CONFIGURATION.md) | Proposed GitHub presentation settings |

Third-party license files shipped with distributions (for example DejaVu) are preserved under `src/main/resources/fonts/` and packaged `licenses/` folders.

**SmartSlot application source is not automatically assigned an open-source license.** See the copyright proposal document for author approval.

---

## UNRELATED_COHOSTED_APP isolation

SmartSlot may share only a local MySQL **server host**. It uses a dedicated database and account and must never access or modify UNRELATED_COHOSTED_APP or unrelated schemas.
