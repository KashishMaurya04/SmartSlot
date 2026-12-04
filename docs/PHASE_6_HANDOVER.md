# Phase 6 Handover

Phase 5 is **officially closed and committed** (2026-12-04). Do not start Phase 6 until separately authorized.

See `docs/PHASE_5_FINAL_ENGINEERING_CLOSURE_REPORT.md` and `docs/PHASE_5_DYNAMIC_LAYOUT_REMEDIATION_REPORT.md`.

## Phase 5 exit evidence (do not regress)

| Item | Value |
|---|---|
| Demonstration baseline | **883** records · 16 tables |
| Strict reference | **688** (unchanged) |
| Historical demonstration | **818** (evidence only) |
| Preserved drafts | **184**, **185** (Backtracking 70.14), **212** (Greedy 74.67) |
| Preserved solver runs | **109**, **110**, **155** |
| Operator live IT (2026-12-04) | **257/257** (217 offline + 40 IT) · COMPARE_OK |
| Final offline after UI layout | **227/227** |
| Operator layout GUI acceptance | Accepted 2026-12-04 |
| Phase 5 commit subject | `feat: implement explainable timetable scheduling engine and algorithm comparison` |

## Recommended Phase 6 scope

1. Operational timetable activation / archive policy
2. Full version lineage (safe parent graphs beyond null-parent drafts)
3. Ranked repair search
4. Parallel algorithm comparison (true concurrent runners)
5. Faculty leave + substitute workflow
6. Simulated annealing (optional P2)
7. CSV / printable export polish
8. Undo/redo and richer solver history UI
9. Soft-constraint optimization (daily distribution / subject spread)
10. Optional DB-level uniqueness if duplicate protection must survive raw SQL

## Integration points already present

- `TimetableSchedulingService.saveDraft` / `listSavedTimetables` / `loadSavedTimetable`
- `ScheduleContentFingerprint` for content identity
- `ConflictExplainer` → ranked repair input
- `solver_runs` JSON config field → richer telemetry without schema change (prefer)
- `ButtonStyles` — FlatButtonUI fill/foreground STYLE only
- `VisibleCardPanel` / `AdaptiveTableSupport` / `AdaptiveTextSupport` for shell layout
- ADR-025 Java safeguards must remain for any parent linkage

## Do not

- Alter the 16-table schema without approval
- Touch UNRELATED_COHOSTED_APP or shared MySQL server config
- Claim optimality from heuristic solvers
- Delete demonstration drafts 184/185/212 or solver runs 109/110/155 without separate authorization
- Reintroduce unsupported FlatLaf STYLE keys on branded buttons
