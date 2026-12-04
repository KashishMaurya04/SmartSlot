# Scheduling Engine Design (Phase 5)

## Dependency flow

```mermaid
flowchart LR
  UI[Swing Timetable UI] --> Svc[TimetableSchedulingService]
  Svc --> Snap[SchedulingSnapshotRepository]
  Svc --> Prep[SchedulingInputPreparer]
  Svc --> Alg[Greedy / Backtracking]
  Alg --> HC[HardConstraintEngine]
  Alg --> Val[IndependentScheduleValidator]
  Alg --> Score[QualityScorer]
  Svc --> Persist[Draft Timetable Persistence]
  Persist --> TM[TransactionManager / DAOs]
```

The `com.smartslot.scheduler` package has **no** Swing or JDBC dependencies.

## Packages

| Package | Role |
|---|---|
| `scheduler.model` | Problem, assignments, results, enums |
| `scheduler.input` | Snapshot → problem; term purpose policy |
| `scheduler.constraint` | Hard checks + occupancy indexes |
| `scheduler.algorithm` | Greedy + backtracking solvers |
| `scheduler.validation` | Independent reconstruction validator |
| `scheduler.scoring` | Soft quality 0–100 |
| `scheduler.explanation` | Human-readable conflict text |
| `scheduler.metrics` | Timing and search counters |

## Session expansion

`sessions_per_week × periods_per_session` → N occurrences of length D periods (not N×D independent one-period lectures).

## Atomic multi-period assignment

A candidate is a contiguous teaching-slot window where every consecutive pair satisfies `TimeSlotOverlap.areAdjacentTeaching` (same weekday, consecutive period numbers, `prev.end == next.start`).

## Honesty

| Termination | Allowed claim |
|---|---|
| All occurrences assigned, validator clean | Complete |
| Some assigned, none invalid | Valid partial |
| Exhausted search, no limits | Proven infeasible |
| Timeout / cancel / node cap | Not proven infeasible |
| First complete solution | Not globally optimal |

## Persistence boundary

Solvers return in-memory results. Explicit **Save Draft** persists via `timetables` + `timetable_entries` + `solver_runs` in one transaction (null parent for MVP; ADR-025 retained).
