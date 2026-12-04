# Phase 6 Implementation Plan

**Date:** 2026-12-04 (status refresh)
**Baseline HEAD:** `63f2c187990928922b53e8932199032ef9e151b5`
**Phase 5 offline exit:** 227/227 PASS

## Status

| Package | Scope | Status |
|---|---|---|
| **6A** | Conflict diagnosis, ranked repair engine, demo scenarios, Conflict UI | **Implemented** |
| **6B** | Leave service/UI, impact analyzer, substitute finder, substitution service | **Implemented** |
| **6C** | Quality-aware ordering, local search, parallel compare, Timetable UI hooks | **Implemented** |
| Verification | `mvn clean verify`, managed IT **883**, acceptance checklist | **Pending** |
| Commit | Phase 6 git commit | **Not authorized** |

## Inventory (reuse)

| Area | Existing assets |
|---|---|
| Conflicts | `ConflictExplainer`, `ConflictExplanation`, `IndependentScheduleValidator` |
| Candidates | `CandidateGenerator`, `HardConstraintEngine`, `OccupancyState` |
| Solvers | `GreedyScheduler`, `BacktrackingScheduler`, `QualityScorer` |
| Persistence | `JdbcFacultyLeaveDao`, `JdbcSubstitutionDao`, schema V001 |
| UI | `ConflictAnalysisPanel`, `TimetableGenerationPanel`, adaptive layout stack |

## Explicit deferrals

- Simulated annealing
- Operational ACTIVE-timetable substitution when no ACTIVE timetable (simulation remains)
- Full activation / parent-version lineage (ADR-025)
- PDF/print export (Reports placeholder)
- Persistent ranked repair application

## Schema

No migrations. Use existing 16 tables only.

## Documentation (this handoff)

See `docs/PHASE_6_IMPLEMENTATION_REPORT.md` and package reports 6A–6C.