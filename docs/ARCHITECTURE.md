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

- Services define transaction boundaries.
- DAOs use prepared statements and try-with-resources.
- Connection details from environment (`SMARTSLOT_DB_*`).

## Exception Handling Strategy

- Domain/validation → checked or typed runtime exceptions under `exception`
- DAO SQLExceptions wrapped with safe messages
- UI shows user-facing messages; details logged via SLF4J
- No stack traces in dialogs

## Transaction Management

- Single-connection transactional unit for multi-table writes (timetable header + entries)
- Commit on success; rollback on failure
- Read-only queries auto-commit acceptable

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

See `DECISION_LOG.md` (ADR-001…ADR-010).
