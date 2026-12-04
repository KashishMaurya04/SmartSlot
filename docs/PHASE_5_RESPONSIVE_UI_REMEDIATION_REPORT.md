# Phase 5 — Responsive UI, Scrolling and Usability Remediation Report

**Date:** 2026-12-04
**Workspace:** `<SmartSlot-repo-root>`
**Git:** branch `main` · HEAD `43a9cbc` (Phase 5 still uncommitted)
**Verdict:** **PHASE_5_RESPONSIVE_UI_REMEDIATION_COMPLETE_PENDING_OPERATOR_GUI**

---

## 1. Confirmed root causes

| Operator defect | Root cause |
|---|---|
| Open / View and Refresh beyond right edge | Saved-tab controls used a rigid preferred-width chain; long academic-term combo `preferredSize` dictated parent width; no viewport-width tracking in the shell scroll host. |
| Term dropdown expands excessively | `JComboBox` preferred width followed the longest rendered item; no prototype/constraint. |
| Saved table wider than content | Nested preferred widths (`720`/`900` class sizes) plus whole-page horizontal growth when children reported large preferred widths. |
| Mouse-wheel hard / scrollbar clicking | Nested vertical scroll panes (shell + TimetableGenerationPanel outer scroll + tables/text) consumed wheel events without boundary passthrough; unit increments were inconsistent. |
| Large empty saved list | Fixed preferred table viewport height (~160+) independent of row count. |
| Details too far below list | Master list and detail stacked without a bounded split; outer scroll jumped. |
| Clipped summary / Created timestamp | Narrow columns without tooltips; raw `LocalDateTime` preferred width truncated. |
| Initial screen scrolled to bottom | Focus/layout plus prior `resetOuterScroll` / nested scroll interaction left the shell scrollbar away from the module header. |
| “Another operation is already in progress.” | Single shared `AtomicLong busy` for readiness load, term refresh, saved-list refresh, solve, and open — tab selection triggered saved refresh while readiness still held the flag. |

Business logic (scheduling, save draft, duplicate fingerprint, algorithms) was not changed for this remediation.

---

## 2. Files modified / added

### Main / support UI

- `src/main/java/com/smartslot/ui/scheduling/TimetableGenerationPanel.java` — master-detail layout, busy lanes, scroll helpers, compact table viewport, FlowLayout action wrap.
- `src/main/java/com/smartslot/ui/scheduling/TimetableGridPanel.java` — flexible scroll preferred size, combo constraints, NestedScrollSupport, status tooltip.
- `src/main/java/com/smartslot/ui/scheduling/SavedTimetablePresentation.java` — algorithm labels and created formatting (existing helper retained/used).
- `src/main/java/com/smartslot/ui/scheduling/ConflictAnalysisPanel.java` — NestedScrollSupport on text scroll.
- `src/main/java/com/smartslot/ui/shell/MainShellFrame.java` — `ViewportWidthPanel` + `NestedScrollSupport.configurePrimary`.
- `src/main/java/com/smartslot/ui/management/ManagementPagePanel.java` — reduced table preferred width; NestedScrollSupport.
- `src/main/java/com/smartslot/ui/support/NestedScrollSupport.java`
- `src/main/java/com/smartslot/ui/support/ComboBoxLayoutSupport.java`
- `src/main/java/com/smartslot/ui/support/ViewportWidthPanel.java` (**new**)

### Tests

- `SavedTimetablePresentationTest`
- `ComboBoxLayoutSupportTest`
- `ViewportWidthPanelTest`
- `NestedScrollSupportTest`
- `AsyncUiBusyLaneTest`
- Extended `TimetableGenerationPanelEdtTest` (compact master-detail / width assertions)

### Docs

- This report
- `docs/PHASE_5_ACCEPTANCE_CHECKLIST.md`
- `docs/PHASE_5_FINAL_ENGINEERING_CLOSURE_REPORT.md`
- `docs/TIMETABLE_USER_GUIDE.md`
- `docs/PROJECT_STATUS.md`

---

## 3. Layout architecture — before / after

**Before**

- Timetable page wrapped in its own outer `JScrollPane` inside the shell scroll pane.
- Saved tab: term combo + buttons in a preferred-width-sensitive row; large fixed-height table; meta text and grid stacked far below.
- Combos sized by longest item text.
- Shell pad was a plain `JPanel` (did not track viewport width).

**After**

- Timetable tabs sit directly in `BorderLayout.CENTER`; **shell provides the primary vertical scrollbar**.
- Shell host is `ViewportWidthPanel` (`Scrollable` tracks viewport width; horizontal bar policy remains `NEVER`).
- Saved tab: `BorderLayout` controls (term stretches; Refresh / Open / View always in `EAST` FlowLayout) + vertical `JSplitPane` (compact table + summary above; weekly grid below).
- Table viewport height scales with row count and **caps at six visible rows**.
- Combos constrained via `ComboBoxLayoutSupport` + prototype display value on generate form.
- Generate actions use wrapping `FlowLayout` so buttons move to a second row when width is tight.
- Truncated table cells and status labels expose full text via tooltips.

---

## 4. Scrolling corrections

- Removed TimetableGenerationPanel outer nested scroll.
- Removed nested text-area scroll on Generate (shell scrolls the page).
- Kept independent scroll for weekly grid tables and the compact saved list (useful data surfaces).
- `NestedScrollSupport.installBoundaryPassthrough` forwards wheel events to an ancestor scroll pane only at nested boundaries (no recursive re-entry).
- Primary increments: unit 24 / block 96; nested: unit 16 / block 64.
- Opening Generate or Saved resets the shell scrollbar toward the module heading; opening a saved draft brings summary/detail into view without jumping to an empty bottom region.

---

## 5. Background operation corrections

| Lane | Uses |
|---|---|
| `solveBusy` | Generate, Compare, Save Draft |
| `metaBusy` | Load terms, readiness |
| `savedBusy` | Saved list refresh, Open / View |

- Tab-driven saved refresh uses `refreshSavedList(false)` — busy collisions update status quietly (no alarming dialog).
- Programmatic saved-term sync sets `suppressSavedTermEvents` to avoid duplicate refresh storms.
- `savedListEpoch` drops stale list/open completions.
- Controls disabled while their operation runs; busy collision paths re-enable buttons because `AsyncUi` does not invoke `onFinally` when CAS rejects.
- Concurrency guards retained — warnings suppressed only where duplicate automatic refresh was the confirmed cause.

---

## 6. Automated regression results

Command: `mvn clean verify` (offline Surefire only; **no live Failsafe from agent**)

| Metric | Result |
|---|---|
| Exit code | **0** |
| Tests run | **206** |
| Failures | **0** |
| Errors | **0** |
| Skipped | **0** |
| `git --no-pager diff --check` | **exit 0** (CRLF conversion warnings only) |

Prior offline baseline cited by operator: 197. Net new focused UI/support tests raised the offline suite to **206**.

Live integration **40/40** and total **237** figures from the operator brief were **not re-executed** in this agent session.

---

## 7. Actual viewport sizes tested

| Check | Status |
|---|---|
| Automated preferred-width / compact viewport assertions (1024-class form bound, combo ≤260, actions compact, table height cap) | **PASS** (headful EDT test) |
| Manual GUI at 1024×768, 1280×720, 1366×768, 1600×900, 1920×1080 | **Not performed in this session** |
| Windows display scaling 100% / 125% / 150% | **Not performed in this session** |

Do not treat automated layout preferred-size checks as substitute for operator visual acceptance.

---

## 8. Remaining manual GUI verification

1. Maximized and restored windows: Refresh and Open / View fully visible on Saved Timetables.
2. Long academic-term labels: combo ellipsizes/constrains; buttons remain reachable.
3. Mouse-wheel over readiness/result text, saved table, and weekly grid — consistent motion without forced scrollbar clicking.
4. Two-record saved list remains compact; opening 184/185 shows summary near the list and a readable grid.
5. Created timestamps readable (cell + tooltip / summary).
6. Module opens at the heading (not pre-scrolled to bottom).
7. Switching Generate ↔ Saved while readiness loads does **not** show a blocking “already in progress” dialog.
8. Spot-check Phase 4 management tables for overflow after shared ManagementPagePanel change.

---

## 9. Known limitations

- Weekly grid still uses `AUTO_RESIZE_OFF` with its own horizontal scroll when many day columns are present (intentional).
- Nested table scroll remains for data density; boundary passthrough depends on scrollbar visibility/max metrics.
- Application-level duplicate-save and scheduling semantics unchanged; no schema work.
- Demonstration drafts **184** / **185** and the **818**-record dataset were not modified.
- Phase 6 not started.

---

## 10. Git working-tree status

- HEAD: `43a9cbc`
- Phase 5 remains **uncommitted** (engine + UI + docs dirty / untracked as before).
- No commit, push, UNRELATED_COHOSTED_APP access, schema change, or draft deletion performed.

---

## 11. Final readiness verdict

**PHASE_5_RESPONSIVE_UI_REMEDIATION_COMPLETE_PENDING_OPERATOR_GUI**

Supported by: offline **206/206** PASS (`mvn clean verify` exit 0), `git diff --check` clean, confirmed root-cause fixes for layout / scroll / busy lanes. Final demonstration readiness still requires operator GUI acceptance on the live desktop (and any remaining managed IT retest policy already documented separately).
