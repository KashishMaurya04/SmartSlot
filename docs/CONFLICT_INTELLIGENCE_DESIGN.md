# Conflict Intelligence Design (Phase 6)

## Purpose

Turn raw `SchedulingResult` artefacts (violations, unscheduled sessions, solver outcomes) into **actionable, explainable diagnoses** suitable for ranked repair search and the Conflict Analysis UI — without claiming optimality or proven global infeasibility except when `SolverOutcome.PROVEN_INFEASIBLE`.

## Layers

```text
Phase 5: ConflictExplainer  → human narratives per constraint
Phase 6: ConflictDiagnoser  → structured ConflictDiagnosis list (cap 60)
         RankedRepairEngine → bounded RepairRecommendation search
```

## Diagnosis categories

| Category | Typical trigger |
|---|---|
| `HARD_VIOLATION` | Post-solve validator / occupancy breach |
| `UNSCHEDULED_SESSION` | Partial schedule with explained gap |
| `SEARCH_LIMIT` | `TIMEOUT` / `CANCELLED` — does **not** prove infeasibility |
| `PROVEN_INFEASIBLE` | Exhaustive backtracking outcome |

Each `ConflictDiagnosis` carries: stable id, `ConstraintId`, severity, optional session/faculty/batch/room keys, evidence strings, repairable flag.

## Inputs

- Immutable `SchedulingProblem` + in-memory `SchedulingResult` (live generation panel or `ConflictDemoScenarios`).
- Focus diagnosis optional — engine narrows candidate generation to affected session.

## Non-goals

- No JDBC persistence of diagnoses.
- No automatic draft mutation.
- Soft quality alone does not create ERROR-level diagnoses.

## UI contract (`ConflictAnalysisPanel`)

- Source toggle: last in-memory run vs packaged demo scenarios (demo banner).
- Select diagnosis → load ranked repairs asynchronously.
- **Simulate** applies recommendation to a transient rebuild view; **Discard** drops simulation state.

## Related

- `docs/REPAIR_RANKING_MODEL.md`
- `docs/PHASE_6_PACKAGE_6A_REPORT.md`