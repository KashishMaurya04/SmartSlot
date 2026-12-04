# Phase 6 — Package 6A Report (Conflict Intelligence & Ranked Repair)

**Date:** 2026-12-04
**Baseline HEAD:** `63f2c187990928922b53e8932199032ef9e151b5`
**Schema:** unchanged (16 tables)

## Delivered

| Component | Package | Role |
|---|---|---|
| `ConflictDiagnoser` | `scheduler.repair` | Structured diagnoses from `SchedulingResult` (violations, unscheduled, search limits) |
| `ConflictDiagnosis` | same | Categories, severity, session keys, human explanations |
| `RankedRepairEngine` | same | Bounded repair search; each proposal independently rebuilt |
| `RepairRecommendation`, `RepairType`, `RepairSearchBudget` | same | Typed repairs + default budget (8 recs, 40 cands, 5s) |
| `ScheduleRebuild` | same | Deterministic in-memory schedule mutations |
| `ConflictDemoScenarios` | same | Four non-persisted demo problems (banner constant) |
| `ConflictAnalysisPanel` | `ui.scheduling` | Live run vs demo source; diagnoses; ranked repairs; simulate/discard |
| `RankedRepairEngineTest` | test | Diagnosis + repair non-worsening on mini fixtures |

Builds on Phase 5 `ConflictExplainer` narratives; diagnoses/repairs are a separate structured layer.

## Flow

```mermaid
flowchart LR
  R[SchedulingResult] --> D[ConflictDiagnoser]
  D --> UI[ConflictAnalysisPanel]
  UI --> E[RankedRepairEngine]
  E --> V[ScheduleRebuild + Validator]
  V --> REC[Ranked RepairRecommendation list]
```

## Behaviour notes

- Repairs: `RELOCATE_SESSION`, `REASSIGN_ROOM`, `REASSIGN_FACULTY`, `INSERT_UNSCHEDULED`, `SWAP_SESSIONS` (bounded enumeration).
- **In-memory simulation only** — not persisted; limitations recorded on each recommendation.
- Demo scenarios: `UNSCHEDULED_NO_FACULTY`, `FACULTY_CLASH`, `ROOM_CLASH`, `COMPLETE_VALID_BASELINE` (see `ConflictDemoScenarios`).
- UI long work off EDT (`SwingWorker` pattern consistent with Phase 5).

## Offline tests (Package 6A)

| Class | `@Test` methods |
|---|:---:|
| `RankedRepairEngineTest` | 4 |

Full-suite agent `mvn verify` (2026-12-04): **245/245** · Failures 0 · Errors 0 · Skipped 0 · BUILD SUCCESS (includes Phase 5 + Phase 6 tests).

## Deferred from 6A

- Persistent repair application to drafts/ACTIVE timetables
- Repair-driven draft save workflow

## Gate

**IMPLEMENTED** — operator GUI verification and full offline suite remain open.