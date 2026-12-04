# Phase 5 GUI Remediation Report

**Date:** 2026-12-03
**Base:** Phase 5 live verification accepted (174 unit + 38 IT = 212; smoke 688/688)
**Scope:** Timetables / Conflict Analysis demonstration usability only
**Commit/push:** none

## Root causes

1. **Clipped Generate button / crowded controls** — all fields and actions lived in a single `FlowLayout` row that overflowed typical laptop content widths (~1280–1366).
2. **Raw enum text** — `JComboBox` rendered `SchedulingPurpose.name()` (`CURRENT_DRAFT`) instead of a display label.
3. **Always-visible acknowledgement** — demo checkbox was always shown; term calendar end state was not consulted via `AppClock` / `TermEditPolicy`.
4. **Blank result / preview panels** — no instructional empty state before generation; result area and grid started empty grey.
5. **Missing readiness** — snapshot metrics and `SchedulingReadinessService` were not surfaced on the Timetables screen.
6. **Compare not obvious** — comparison was buried as a third algorithm combo value without a dedicated action.

## UI improvements implemented

- Responsive **GridBagLayout** form card (two field rows + action row): term, purpose, algorithm, timeout, Refresh, Generate, Compare, Cancel, Save Draft.
- Outer vertical scroll for the Timetables body; form preferred width kept within common workspace sizes.
- Human-readable purpose labels via `SchedulingPurpose.displayLabel()`.
- Conditional ended-term acknowledgement using injected `AppClock`.
- Async readiness summary (sessions, periods, faculty, batches, rooms, slots, readiness warnings).
- Instructional empty / running / complete / partial result presentation via `SchedulingResultFormatter`.
- Quality N/A / provisional / final / invalid preserved; Save Draft gated on complete + FINAL.
- Timetable grid empty states, wider readable cells, batch/faculty/room views unchanged in concept.
- Conflict panel shows quality breakdown and clarifies search rollback metric.
- Backtrack counter **not** changed in solvers; UI labels it as “Search rollbacks (state undos after each explored child)” — includes recursive restoration, not only failed branches.
- `@Deprecated` added on `QualityScore.provisional()` to match the deprecation javadoc.

## Production scheduling / persistence impact

| Area | Changed? |
|---|---|
| Greedy / backtracking algorithms | **No** |
| Hard constraints / validator / scoring formulas | **No** (presentation only) |
| Save Draft transaction / fingerprint / advisory lock / ADR-025 | **No** |
| New read helper `loadSnapshotForReadiness` | **Yes** (read-only; no writes) |
| Schema / seeds / term dates | **No** |

Accepted live IT evidence (212 tests, 688 baseline) remains valid for persistence behaviour. Re-run live IT only if the operator wants confirmation of the new read path; not required for write-path regression.

## Offline verification (agent)

```text
mvn clean verify → BUILD SUCCESS
Tests run: 180, Failures: 0, Errors: 0, Skipped: 0
git diff --check → EXIT:0
```

## Remaining operator GUI checks

1. Login → Timetables opens without clipped Generate button at 1366×768 and 1920×1080.
2. Purpose shows readable labels; acknowledgement hidden for non-ended ACTIVE calendar (if testing before end date) and required for expired demonstration purpose after end date.
3. Readiness metrics populate after term selection.
4. Empty-state instructions visible before generate; progress text during run; Cancel works.
5. Generate + Compare show completeness / quality / hard violations separately.
6. Batch / faculty / room preview readable; lunch row and multi-period `[Np]` markers visible after generate.
7. Save Draft stays disabled until complete FINAL result; preview does not write DB.
8. Conflict analysis refresh after a run.
9. Logout / Phase 4 modules still healthy.

## Status

`PHASE_5_GUI_READY_FOR_FINAL_VERIFICATION`

Phase 5 is **not** declared officially closed.
