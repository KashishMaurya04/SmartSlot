# SmartSlot — System Architecture Guide

Derived from the implemented codebase and `ARCHITECTURE.md`. Phase 8 consolidates examiner-facing diagrams.

---

## Presentation layer

Swing + FlatLaf views under `com.smartslot.ui` (frames, panels, dialogs). Components are created/updated on the EDT. Long DB/scheduling work uses `SwingWorker` / background executors with progress and cancellation where solvers run.

## Controller layer

`com.smartslot.controller` coordinates UI events → service calls, maps results to view models, and avoids SQL.

## Service layer

`com.smartslot.service` owns business rules: authentication, academic validation, scheduling orchestration, conflict/repair use-cases, leave/substitute analysis, timetable draft persistence, transaction boundaries via JDBC connection providers.

## Scheduling engine

`com.smartslot.scheduler.*` is pure Java over domain/DTO snapshots. No Swing, no JDBC. Includes algorithms, constraint validators, quality scoring, conflict diagnosis, repair ranking, substitute ranking, parallel comparison helpers.

## DAO layer

Interfaces under `com.smartslot.dao` with JDBC implementations under `dao.jdbc`. Prepared statements, try-with-resources, no shared static `Connection`.

## JDBC connection management

- `AppConfigResolver` → complete `AppConfig`
- `JdbcDataSourceFactory` → `MysqlDataSource` (non-pooled)
- `DataSourceConnectionProvider` opens connections on demand
- Services manage commit/rollback for multi-statement units of work

## MySQL database

Database `smartslot_db`, runtime user `smartslot_app@localhost`, schema V001 (**16** tables). Application runtime grants are DML-oriented (SELECT/INSERT/UPDATE/DELETE).

## Authentication

PBKDF2-HMAC-SHA256 password hashing with unique salt and constant-time verify. Session DTO after successful login. Explicit first-admin bootstrap is a separate operator tool — not used during demonstration.

## DPAPI configuration

On Windows, database password may be stored under `%LOCALAPPDATA%\SmartSlot` protected by DPAPI. Precedence: complete explicit env vars override local store; incomplete env does not fall back.

## Transaction management

DAO/service methods obtain connections from the provider; multi-step writes use explicit commit/rollback. Managed Failsafe ITs rely on rollback isolation for live tests.

## Application lifecycle

`SmartSlotApplication` → lifecycle bootstrap → FlatLaf → login → shell. Shutdown closes resources via `ApplicationLifecycle` (no leaked shared connection).

---

## Diagram 1 — High-level system architecture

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

---

## Diagram 2 — Application component architecture

```mermaid
flowchart LR
  APP[app.SmartSlotApplication]
  UI[ui.*]
  C[controller.*]
  S[service.*]
  D[dao.jdbc.*]
  SCH[scheduler.*]
  M[model / dto]
  CFG[config]
  APP --> UI --> C --> S
  S --> D
  S --> SCH
  S --> M
  SCH --> M
  D --> M
  CFG --> D
```

---

## Diagram 3 — Timetable generation sequence

```mermaid
sequenceDiagram
  participant U as Operator
  participant P as Timetable UI
  participant C as Controller
  participant S as Scheduling Service
  participant D as DAOs
  participant A as Scheduler Algorithm
  U->>P: Select term, algorithm, purpose
  P->>C: Generate request
  C->>S: Build problem + run solve off-EDT
  S->>D: Load academic snapshot
  D-->>S: Domain data
  S->>A: Schedule(problem, limits)
  A-->>S: ScheduleResult
  S->>S: Independent validate + quality score
  opt Persist DRAFT
    S->>D: Transactional save timetable + entries + solver_run
  end
  S-->>P: Result DTO
  P-->>U: Grid, score, status
```

---

## Diagram 4 — Conflict detection and repair workflow

```mermaid
flowchart TD
  A[Load timetable / preview] --> B[Conflict diagnosis]
  B --> C{Hard conflicts?}
  C -->|yes| D[Ranked repair recommendations]
  C -->|no| E[Show clean / soft notes]
  D --> F[Operator selects repair]
  F --> G[What-if simulate]
  G --> H{Accept?}
  H -->|discard| I[Restore original view]
  H -->|persist apply| J[Deferred — not demo workflow]
```

---

## Diagram 5 — Faculty substitution workflow

```mermaid
flowchart TD
  L[Select leave / date / source] --> M{Source mode}
  M -->|Operational / draft| N[Load affected sessions from data]
  M -->|Demonstration scenario| O[In-memory fixtures]
  N --> P[Eligibility filters]
  O --> P
  P --> Q[Deterministic ranking]
  Q --> R[Explain factors + rejections]
  R --> S[UI: eligible list or no-eligible reasons]
```

---

## Diagram 6 — Secure startup workflow

```mermaid
sequenceDiagram
  participant L as Start-SmartSlot.ps1 / java -jar
  participant A as SmartSlotApplication
  participant R as AppConfigResolver
  participant H as DatabaseStartupVerifier
  participant UI as Login UI
  L->>A: Launch JVM
  A->>R: Resolve config
  alt Complete SMARTSLOT_DB_*
    R-->>A: Env config
  else Local DPAPI store
    R-->>A: Decrypted local config
  else Incomplete / missing
    R-->>A: Incomplete
  end
  A->>H: Health + schema identity checks
  alt Healthy
    H-->>UI: Show login
  else Unhealthy
    H-->>UI: Actionable error + Database settings
  end
  UI->>UI: Auth service PBKDF2 verify
```

---

## Reports layer (Phase 8.1)

`ui.reports.ReportsPanel` calls `ReportingService` for read-only `ReportDocument` payloads. CSV/PDF/print exporters consume the same document. PDF uses Apache PDFBox. No schema changes.

## Related documents

- `ARCHITECTURE.md` — package rules and dependency direction
- `REPORTS_MODULE_GUIDE.md` — report formulas and exports
- `DATABASE_ERD.md` / `DATABASE_DESIGN.md` — schema
- `SECURITY_GUIDELINES.md` — hashing and secrets policy
