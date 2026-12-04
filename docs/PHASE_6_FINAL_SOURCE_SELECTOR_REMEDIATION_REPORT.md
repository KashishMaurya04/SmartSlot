# Phase 6 Final Source Selector Remediation Report

**Date:** 2026-12-04
**Baseline HEAD:** `63f2c187990928922b53e8932199032ef9e151b5`
**Verdict:** `PHASE_6_FINAL_SOURCE_SELECTOR_REMEDIATION_COMPLETE_PENDING_GUI_ACCEPTANCE`

## 1. Verified root cause

Catalog loading was successful (status reported three simulation timetables). The Timetable source and Draft timetable controls were **constructed and populated** but placed in the **same single `FlowLayout` row** as the Approved leave combo.

Long leave labels (faculty code + name + type + dates) caused FlowLayout wrapping. Under the parent `BoxLayout.Y_AXIS`, the filter row’s preferred height remained effectively one line, so the wrapped source/draft controls were **clipped out of the visible area**. This was a layout defect, not a database-loading defect.

## 2. Corrected component hierarchy

```text
Substitutions panel (BorderLayout.NORTH stack)
  SectionHeader
  leaveDateRow (FlowLayout)     — Approved leave + Date
  sourceDraftRow (FlowLayout)   — Timetable source + Draft timetable (or ACTIVE label)
  actionRow (FlowLayout)        — Analyze impact + Refresh data
  modeBanner
  statusLabel
  Affected sessions (adaptive table)
  Eligible substitutes (adaptive table)
  Status / rejected substitutes (adaptive text)
  writeRow — Suggest / Accept / Reject / Cancel
```

Leave and draft combo preferred widths are capped via prototype values so long names cannot push row-2 controls outside the workspace.

## 3. Source selector behaviour

- Always visible on `sourceDraftRow`.
- Modes: Operational (ACTIVE) / Simulation (draft).
- When no ACTIVE timetable: defaults to Simulation; banner explains operational unavailability; source selector remains visible; no auto-activation.

## 4. Draft selector behaviour

- Visible only in Simulation mode.
- Populated from term DRAFT/ARCHIVED timetables via existing `SubstitutionService.listTimetablesForTerm`.
- Labels: name, version, status, quality, id (algorithm appears when encoded in saved name).
- Selection preserved across refresh when still valid.
- Operational mode shows ACTIVE identity label instead of draft combo.

## 5. Catalog loading preserved

`ModuleViewportAware`, Refresh data, Leaves→Substitutions notify, off-EDT load, EDT apply, generation-counter stale protection, historical APPROVED leaves, date init/validation — unchanged in intent.

## 6. Analysis identity

Analysis status text includes faculty, leave ID, date, mode, and draft/ACTIVE timetable identity. Zero-impact results explicitly state they do **not** verify substitute ranking.

## 7. Conflict repair regression

- `Simulate selected repair` enabled only when a repair is selected.
- `Find ranked repairs` gated on available source/problem and diagnosed conflicts.
- Offline `REPAIRABLE_ROOM_CLASH` still yields ≥1 ranked repair (`ConflictRepairableScenarioEdtTest`, `RepairableDemoScenarioTest`).
- Empty repair lists keep honest bounded-search wording.
- No persistent repair application.

## 8. Read-only demonstration note

Operator-visible approved leaves (IDs 8–11, dates Aug–Oct 2026) may legitimately return **zero affected sessions** against weekly draft timetables when the leave weekday/faculty does not intersect scheduled teaching. That is not a substitute-ranking failure.

Deterministic offline fixture: `SubstitutionSimulationFixtureTest` (affected session + ranked eligible + rejections). Do not invent DB overlaps; do not alter leave ID 11.

## 9. Files

**Modified:** `SubstitutionManagementPanel.java`, `ConflictAnalysisPanel.java`, Phase 6 docs / `PROJECT_STATUS.md`.
**Created:** `SubstitutionSourceSelectorLayoutTest.java`, `ConflictRepairableScenarioEdtTest.java`, this report.

## 10. Offline verification

`mvn clean verify` (2026-12-04):

- Tests run: **261**
- Failures / errors / skipped: **0 / 0 / 0**
- Duration: **~22.7 s**
- Maven exit code: **0**
- `git --no-pager diff --check` exit code: **0**
- No FlatLaf UnknownStyleException or unexpected EDT failures in the offline suite

## 11. Isolation

No UNRELATED_COHOSTED_APP, schema, DB writes, leave/timetable mutation, activation, commit, or Phase 7.

## 12. Operator GUI checklist

1. Open Substitutions after Dashboard term selection.
2. Confirm **Row 2** shows Timetable source and Draft timetable (or ACTIVE label).
3. Narrow window (~720px): both rows remain fully visible; Analyze/Refresh unclipped.
4. Long leave name does not hide source/draft.
5. Select leave → date filled; select draft → Analyze enabled; run analysis; identity block lists leave/draft/mode.
6. Simulation write buttons stay disabled.
7. Conflict Analysis → `REPAIRABLE_ROOM_CLASH` → Find ranked repairs → ≥1 repair → Simulate enabled → Discard restores context.
