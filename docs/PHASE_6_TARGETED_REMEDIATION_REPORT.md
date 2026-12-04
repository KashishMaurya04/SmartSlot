# Phase 6 Targeted UI and Conflict Intelligence Remediation Report

**Date:** 2026-12-04
**Baseline HEAD:** `63f2c187990928922b53e8932199032ef9e151b5`
**Scope:** Targeted remediation only — no Phase 7, no schema change, no commit
**Verdict:** `PHASE_6_TARGETED_REMEDIATION_COMPLETE_PENDING_GUI_REVERIFICATION`

## 1. Substitutions button clipping — root cause

**Confirmed cause:** the filter and action controls previously lived in a single `FlowLayout` region sized under a one-line preferred height (BorderLayout/stack interaction). When controls wrapped to a second line, only a thin horizontal strip of the wrapped buttons remained visible.

**Fix:** stacked layout with separate filter row, analyze action row, mode banner, adaptive content stack (`BoxLayout.Y_AXIS` + `BorderLayout.NORTH`), and write-action row. Preferred toolbar height is the sum of filter + action rows so wrapped controls keep full button height.

## 2. Oversized empty Substitution tables

**Cause:** tables expanded into leftover workspace without content-adaptive viewport sizing.

**Fix:** reuse `AdaptiveTableSupport` on affected sessions and substitute candidate tables; `AdaptiveTextSupport` on rejected/status text; empty state stays compact (header + minimal body).

## 3. Leave / date / source workflow

- Leave combo labels: faculty code + name, leave type (Full/Partial day), date or range; stable leave ID retained internally.
- Selecting a leave initializes the analysis date to the leave start (`initialDateForLeave`).
- Dates outside the leave range are rejected with an explicit dialog.
- Empty affected-session results explain that no teaching sessions overlap the date.
- When no ACTIVE timetable exists: clear explanation, prefer draft simulation, draft selector, operational writes disabled, prominent `SIMULATION — NOT WRITING TO DATABASE` banner.
- Changing leave / date / source / draft clears stale sessions and substitute recommendations.

## 4. Conflict Analysis layout

- Empty diagnoses hide Conflicts / Ranked Repairs lists (`listsRow` invisible).
- Complete valid schedules show a meaningful “no conflict list needed” message instead of two blank white panels.
- `AdaptiveListSupport` sizes conflict/repair lists by visible item count with bounded scrolling.

## 5. Human-readable diagnostics

- `HardConstraintEngine` attaches session identity, faculty, batch, room, and slot to violations.
- `DiagnosisPresentation` resolves names from the scheduling snapshot; omits `=null` evidence; distinguishes “repair operations may apply” vs “a feasible ranked repair was found”.
- Technical constraint codes remain visible for engineering traceability.

## 6. Original no-repair result (faculty double-booking demo)

**Established causes (not a single silent UI bug):**

1. **Multi-violation injection:** faculty time overlap also produced batch/room/mandatory-faculty hard violations — labeled `Faculty double-booking (multi-violation)`.
2. **Missing session identity (historical):** older `ConstraintViolation.of(...)` paths left `sessionGroupId` null, so repair focus could not map to an assignment. Remediated by enriching violation construction.
3. **Single-room fixtures:** room-only reassignment had no alternate classroom.

Bounded search with no improving candidate remains an honest empty recommendation set — not claimed as global infeasibility.

## 7. Reliable repairable demonstration

- New primary demo: `REPAIRABLE_ROOM_CLASH` using `feasibleTwoBatchTwoRoomProblem()`.
- Controlled in-memory room clash; alternate classroom available; session identity preserved.
- `RepairableDemoScenarioTest` asserts ≥1 independently rebuilt feasible repair and that the original broken result object remains invalid.
- Control: `UNSCHEDULED_NO_FACULTY` — honest empty repair set.
- `FACULTY_CLASH` retained and labeled as multi-violation.

## 8. Faculty Leaves usability

- Type/status columns: Full day / Partial day; Pending / Approved / Rejected / Cancelled.
- Reason and partial-day slot range via tooltips.
- Approve/Reject enabled only for PENDING; Cancel for PENDING/APPROVED; Preview when a row is selected.
- **Reject is schema-supported** (`LeaveStatus.REJECTED`).
- Impact preview prefixes OPERATIONAL vs DRAFT SIMULATION context.
- No leave records modified by this remediation.

## 9. Regression tests added

| Test | Focus |
|---|---|
| `SubstitutionPanelLayoutTest` | toolbar height, button preferred size, empty table compact height, leave date helpers |
| `ConflictAnalysisAdaptiveLayoutTest` | hide empty lists; complete-valid messaging |
| `RepairableDemoScenarioTest` | repairable room clash; honest no-repair; presentation omits null evidence |

Existing Phase 6 suite preserved.

### Actual `mvn clean verify` (2026-12-04)

- Tests run: **251**
- Failures: **0**
- Errors: **0**
- Skipped: **0**
- Duration: **~37.7 s**
- Exit code: **0** (BUILD SUCCESS)

### Actual `git --no-pager diff --check`

- Exit code: **0**

## 10. Database / isolation

- No DB writes, migrations, seeds, MySQL restarts, or UNRELATED_COHOSTED_APP access in this remediation.
- Expected baseline **883** / drafts **184,185,212** / solvers **109,110,155** / five leaves unchanged by agent work.

## 11. Targeted manual GUI checklist

- [ ] Substitutions: Analyze + write buttons fully visible at ~1100px and ~720px widths
- [ ] Substitutions: empty affected sessions / candidates compact; unused area light grey
- [ ] Leave select sets date inside leave range; out-of-range date blocked with message
- [ ] No ACTIVE timetable → simulation banner; Suggest/Accept/Reject/Cancel disabled
- [ ] Changing leave/date/source clears stale tables
- [ ] Conflict Analysis on COMPLETE live result: no oversized empty lists; meaningful message
- [ ] Demo `REPAIRABLE_ROOM_CLASH`: ranked repair found; Simulate/Discard; no DB write
- [ ] Demo `UNSCHEDULED_NO_FACULTY`: honest no-repair message
- [ ] Faculty Leaves: readable type/status; reason tooltip; Reject only when PENDING
- [ ] No FlatLaf UnknownStyleException / unexpected EDT errors in console

## 12. Remaining limitations

- Persistent repair application still deferred.
- Operational substitution writes still require ACTIVE timetable.
- Faculty multi-violation demo may still yield no single-focus repair within budget — intentional honesty.
- GUI re-verification by operator required before acceptance.
