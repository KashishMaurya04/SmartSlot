# SmartSlot — Architecture

## Architectural Overview

SmartSlot is a **layered modular monolith**. A single JVM process hosts the Swing UI, application services, JDBC DAOs, and an isolated scheduling engine. This fits an MCA individual project: one deployable artifact, clear boundaries, and viva-friendly structure.

## Why MVC + Service + DAO

| Concern | Approach |
|---|---|
| UI volatility | Swing views/controllers stay thin |
| Business rules | Services own validation and orchestration |
| Persistence | DAOs encapsulate SQL/JDBC |
| Algorithms | Scheduler is pure Java over domain snapshots |
| Testing | Services/scheduler testable without GUI; DAOs tested against smartslot_db only |

## Layered Architecture

```text
┌──────────────────────────────────────────┐
│ Presentation (ui.frame/panel/dialog)     │
├──────────────────────────────────────────┤
│ Controllers (controller)                 │
├──────────────────────────────────────────┤
│ Services (service)                       │
├───────────────┬──────────────────────────┤
│ DAO (dao/jdbc)│ Scheduler (scheduler.*)  │
├───────────────┴──────────────────────────┤
│ Domain model / DTO (model, dto)          │
├──────────────────────────────────────────┤
│ Config / util / exception                │
└──────────────────────────────────────────┘
              │
              ▼
         MySQL smartslot_db
```

## Package Responsibilities

| Package | Responsibility |
|---|---|
| `app` | Entry point, bootstrap |
| `config` | Environment and application settings |
| `model` | Domain entities/enums |
| `dto` | Transfer objects / scheduler I/O |
| `dao` / `dao.jdbc` | Persistence contracts and JDBC |
| `service` | Business use-cases |
| `controller` | UI workflow coordination |
| `scheduler.*` | Constraints, algorithms, scoring, explanation, repair, concurrency |
| `ui.*` | Swing presentation |
| `exception` | Typed application errors |
| `util` | Shared helpers |

## Dependency Direction

Allowed:

- `ui` → `controller` → `service` → (`dao`, `scheduler`)
- `service` → `model` / `dto`
- `scheduler` → `model` / `dto` only
- `dao.jdbc` → `model` / JDBC APIs

Forbidden:

- `ui` → SQL / JDBC
- `dao` → Swing
- `scheduler` → Swing / JDBC / MySQL

```mermaid
flowchart TD
  UI[ui] --> CTRL[controller]
  CTRL --> SVC[service]
  SVC --> DAO[dao.jdbc]
  SVC --> SCH[scheduler]
  DAO --> DB[(smartslot_db)]
  SCH --> DOM[model/dto]
  SVC --> DOM
```

## Application Workflows

### Authentication

1. Login view collects credentials.
2. Controller calls auth service.
3. Service verifies hash, creates session DTO.
4. UI navigates to dashboard on success.

### Scheduling

1. Service loads academic snapshot via DAOs into immutable problem DTO.
2. Scheduler algorithm produces `ScheduleResult` (assignments, conflicts, metrics).
3. Service persists accepted timetable transactionally.
4. UI renders grid + explanations.

### Database Interaction

- `AppConfigResolver` loads explicit `SMARTSLOT_DB_*` or per-user DPAPI local store (`%LOCALAPPDATA%\SmartSlot`); incomplete explicit env does not fall back.
- `JdbcDataSourceFactory` builds a non-pooled `MysqlDataSource` only after `requireCompleteDatabaseConfig()`.
- `DataSourceConnectionProvider` opens connections on demand (no shared mutable `Connection`).
- DAOs are Connection-first: they never commit, roll back, or close a caller-owned connection.
- Services (future) and `TransactionManager` own transaction boundaries.
- Explicit SELECT column lists and `PreparedStatement` only; no `SELECT *` in production DAOs.
- `SchedulingSnapshotRepository` loads academic-term inputs for future solvers without algorithm coupling.
- Optional operator probe: `com.smartslot.tools.ReadOnlyJdbcSmokeProbe`.
- Live integration tests: Maven profile `db-it` (Failsafe); offline Surefire excludes `*IT.java`.

## Exception Handling Strategy

- Hierarchy under `com.smartslot.exception`: `PersistenceException` → configuration / connection / data-access / integrity / transaction
- `SqlExceptionTranslator` maps SQLState `23*` to `DataIntegrityException`
- Messages must never include passwords, connection secrets, or password hashes
- UI shows user-facing messages; details logged via SLF4J
- No stack traces in dialogs

## Transaction Management

- `TransactionManager.executeInTransaction` sets auto-commit false, commits on success, rolls back on failure, restores auto-commit, and closes the connection
- Participating DAO methods receive the same `Connection` and must not independently commit
- Nested transactions are not supported
- MySQL DDL may implicitly commit and is outside this manager’s scope
- Read-only multi-query consistency may also use one transactional connection (as `SchedulingSnapshot` does)

## Concurrency Strategy

- Swing EDT for UI
- `SwingWorker` / `ExecutorService` for generation
- Parallel solvers receive independent immutable snapshots
- Cancellation via interrupt/future cancel + cooperative checks

## Design Patterns

- MVC (UI)
- Service layer
- DAO
- Strategy (pluggable solvers)
- DTO / immutable records for scheduler I/O
- Factory/builder for problem assembly (as needed)

## Scalability Considerations

MVP targets single-institution local use. Horizontal scaling is out of scope. Performance gains come from heuristics, indexes, and bounded search—not distributed compute.

## Architectural Decisions

See `DECISION_LOG.md` (ADR-001…ADR-026).

## Phase 2 persistence boundary (closed 2026-12-01)

- Layered modular monolith: UI → controllers/services → JDBC DAOs → MySQL `smartslot_db`
- Connection-first DAOs; `TransactionManager` owns commit/rollback
- Runtime account DML-only; no schema changes from application code
- ADR-025: composite timetable parent FK retained; DAO same-term parent consistency is a temporary MCA mitigation, not production DB integrity
- Ancestry-cycle validation and academic-term immutability required before user-facing timetable versioning

## Phase 3 desktop shell (closed 2026-12-02)

- `ApplicationContext` composition root; `DesktopApplicationController` login↔shell lifecycle
- UI must not run SQL; auth/dashboard services use TransactionManager on background workers
- Local `SessionManager` (not JWT); logout clears session generation to ignore stale callbacks
- Live baseline: **688** records / users=1 after authorized AdminBootstrap (Phase 2 seed remains **687** / users=0 historically)
- ADR-025 limitations unchanged; ADR-026 covers PBKDF2 + explicit bootstrap

## Phase 4 academic management (formally accepted 2026-12-03)

- `AcademicServices` bundle wired from `ApplicationContext`
- Management panels via `AcademicModuleFactory` replace Phase 4 placeholders
- Writes require authenticated ADMIN session; deactivation prefers soft flags with dependency checks
- Working term is session-scoped (`WorkingTermContext`); distinct from persisted term status and calendar dates
- Availability editor preserves missing-row = unavailable; Save uses targeted insert/update
- Workspace open requires successful module construction; `AvailabilityManagementPanel` initializes `GridBlueprint` before `JTable`
- Phase 5 scheduling engine + Timetables/Conflicts UI implemented; design: `docs/SCHEDULING_ENGINE_DESIGN.md`
- Phase 6 (2026-12-04): `scheduler.repair` (diagnosis + ranked repair), `scheduler.optimize`, `scheduler.parallel`; `FacultyLeaveService` + `SubstitutionService` on existing DAOs; Conflict / Leave / Substitution UI — see `docs/PHASE_6_IMPLEMENTATION_REPORT.md`
- Phase 7: activation, persistent repairs, reports — `docs/PHASE_7_HANDOVER.md`
- ADR-025 / advisory-lock concurrency limitations unchanged
