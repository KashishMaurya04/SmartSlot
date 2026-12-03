# Phase 5 — Scheduling Engine Handover

**Status:** Prepared for authorization — **Phase 5 not started**  
**Depends on:** Phase 4 formally accepted (2026-12-03); Phase 4 Git commit when operator authorizes  
**Demo:** 7 December 2026 (Phase 4 academic management is the current demonstration surface)

## Purpose

Hand off a stable academic-data foundation so Phase 5 can implement the **greedy timetable generator**, persistence, and explainable views without revisiting Phase 4 master-data contracts.

## Inputs Phase 5 must consume

| Input | Source | Notes |
|---|---|---|
| Academic term | `academic_terms` + session `WorkingTermContext` | Prefer working term; respect CLOSED / calendar-end warnings |
| Teaching requirements | `teaching_requirements` | `sessions_per_week` × `periods_per_session`; mandatory or flexible faculty |
| Qualifications | `faculty_subjects` | Hard filter for assignment |
| Availability | `faculty_availability` | **Missing row = unavailable** (ADR-029) |
| Time slots | `time_slots` | Teaching slots; overlap/adjacency rules already in services |
| Rooms / batches / subjects / faculty | Master tables | Soft-active flags; dependency-protected deactivation |
| Readiness | `SchedulingReadinessService` | Pre-check only — not a schedule |

Contracts: `docs/SCHEDULING_INPUT_CONTRACT.md`, `docs/ACADEMIC_VALIDATION_RULES.md`.

## Architecture boundaries (unchanged)

- `scheduler` package: **no** Swing, **no** JDBC
- UI → Controllers → Services → DAO; solvers invoked from services/workers off the EDT
- Hard constraints never intentionally violated; distinguish hard vs soft / feasibility vs quality
- Timeout and cancellation required; do not claim optimality or proven infeasibility without evidence
- Persist via existing `timetables` / `timetable_entries` schema; honor **ADR-025** parent consistency

## Suggested Phase 5 P0 slice

1. Domain model for scheduling problem + solution snapshot  
2. Greedy constructive solver with hard-constraint checks  
3. Persist draft/active timetable; dashboard/timetable views  
4. Basic conflict listing (full explanation/repair ranking may span Phase 6)  
5. Progress + cancel on long runs (`UiWorkers` / `SwingWorker`)  
6. Offline unit fixtures + Failsafe IT with rollback/savepoint harness (preserve **688**)

## Explicitly out of Phase 5 unless re-authorized

- Simulated Annealing (P2)
- Full backtracking comparison UI (P1 — only if time)
- Leave/substitute workflows (later)
- Schema expansion beyond approved 16 tables without separate approval

## Data / ops constraints for implementers

- Use only `smartslot_db` / `smartslot_app@localhost`
- No UNRELATED_COHOSTED_APP access; no root runtime; no seed/migration re-runs without approval
- Preserve reference academic term dates and 688 baseline unless operator authorizes change
- Managed dataset mode remains dual-property explicit confirmation only

## Entry criteria

1. Operator authorizes Phase 4 Git commit (optional but preferred before Phase 5 churn)  
2. Operator **explicitly authorizes Phase 5**  
3. Smoke still `SMOKE_OK` at 688/users=1 before mutating scheduling tables in live IT
