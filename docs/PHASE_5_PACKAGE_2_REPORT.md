# Phase 5 — Package 2 Report (Interface & Persistence)

**Date:** 2026-12-03
**Base HEAD:** `43a9cbc` (Phase 4)

## Delivered

- `TimetableSchedulingService` — prepare / solve / compare / explicit `saveDraft`
- Snapshot fingerprint staleness check before draft save
- DRAFT persistence into `timetables` + `timetable_entries` + `solver_runs` (null parent; ADR-025)
- Swing modules: `TimetableGenerationPanel`, `TimetableGridPanel` (batch/faculty/room), `ConflictAnalysisPanel`
- Wired through `ApplicationContext`, `AcademicModuleFactory`, `DesktopApplicationController`, `MainShellFrame`
- Background solve via existing `AsyncUi` / session-aware busy flag; cooperative cancel token

## Persistence policy (MVP)

| Action | DB effect |
|---|---|
| Generate / Compare | In-memory preview only |
| Save Draft | Atomic TX; complete+valid only |
| Activation | Not implemented (Phase 6) |

## Offline verification

```text
mvn clean verify → BUILD SUCCESS (160 offline tests)
```

GUI checks remain operator-dependent (see `PHASE_5_ACCEPTANCE_CHECKLIST.md`).

## Gate

**PASSED** for essential Package 2 implementation. Proceeding to Package 3.
