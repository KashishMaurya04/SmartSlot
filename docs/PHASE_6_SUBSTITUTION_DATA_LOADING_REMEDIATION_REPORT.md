# Phase 6 Substitutions Data-Loading Remediation Report

**Date:** 2026-12-04
**Baseline HEAD:** `63f2c187990928922b53e8932199032ef9e151b5`
**Scope:** Package 6B Substitutions functional data-loading remediation only
**Verdict:** `PHASE_6_SUBSTITUTION_DATA_LOADING_REMEDIATION_COMPLETE_PENDING_GUI_REVERIFICATION`

## 1. Verified root cause — empty approved-leave dropdown

**Confirmed execution sequence:**

1. `DesktopApplicationController.openShell` calls `AcademicModuleFactory.createAll`, which **eagerly constructs** every management panel, including `SubstitutionManagementPanel`.
2. The panel previously called `reloadLeaves()` only from the constructor.
3. Unlike `FacultyLeaveManagementPanel`, Substitutions had **no Refresh button** and did **not** implement `ModuleViewportAware`.
4. `MainShellFrame.showModule` invokes `onModuleShown()` only for `ModuleViewportAware` modules — Substitutions never reloaded on navigation.
5. Faculty Leaves recovers via its Refresh action / re-open workflow; Substitutions could remain on an empty combo if the one-shot constructor load failed, raced, or was never revisited after leave approvals.

**Not confirmed as the sole leave-empty cause:** historical-date filtering (no such filter existed). Status filtering to `APPROVED` is intentional and correct.

## 2. Verified root cause — empty draft-timetable dropdown

**Confirmed:**

1. Draft loading (`refreshTimetables` / `listTimetablesForTerm`) required `WorkingTermContext.getSelectedTermId()`.
2. Working term is selected asynchronously in `DashboardService.resolveSelectedTerm` during `refreshDashboard`, which runs **after** module construction.
3. At constructor time `termId` was typically `0` → early return with only the placeholder `(select draft)` from `refreshDraftChoices` / source-box init.
4. Without module-show reload, drafts never populated after the dashboard selected the term.
5. Absence of an ACTIVE timetable was **not** required to block draft loading once a term exists — simulation drafts load independently.

## 3. Corrected data-loading path

```text
User opens Substitutions (or Refresh / leave workflow notify)
  → ModuleViewportAware.onModuleShown / reloadData()
  → AsyncUi (off EDT): FacultyLeaveService.listAll → approvedOnly
                      FacultyService.listAll
                      if term selected: SubstitutionService.isOperationalMode
                                         + listTimetablesForTerm
  → EDT applyCatalog: leave combo, date init, draft combo, status messages
  → Analyze enabled only when leave + valid date + (draft if simulation) + term ready
```

## 4. Service / DAO / UI changes

| Area | Change |
|---|---|
| UI | `SubstitutionManagementPanel` implements `ModuleViewportAware`; Refresh data; status states; Analyze gating |
| UI | `SubstitutionCatalogSupport` — approved filter, draft eligibility, date validation, labels |
| Factory | Leaves `onDataChanged` also calls `SubstitutionManagementPanel.reloadData()` |
| DAO/Service | Unchanged APIs; still uses `listAll` + `listTimetablesForTerm` |

No schema, migration, or persistent write-path changes.

## 5. Lifecycle

- Constructor: UI only; deferred load message.
- `onModuleShown`: reliable catalog reload after term selection.
- Refresh data: explicit operator reload.
- Leaves approve/reject/cancel/create: notifies Substitutions reload.

## 6. Filtering behaviour

- Approved selector: `APPROVED` only (excludes PENDING/REJECTED/CANCELLED).
- Historical approved leaves remain eligible (no “before today” exclusion).
- Simulation drafts: `DRAFT` and `ARCHIVED` for the working term; ACTIVE not required.
- Operational writes remain disabled without ACTIVE / operational mode.

## 7. Date init / validation

- Leave select → start date.
- Range validation for multi-day leaves.
- Partial-day: analysis date must equal leave start date.
- Invalid selections keep Analyze disabled.

## 8. Loading / empty / error states

Distinct status label + status panel text for loading, no term, no approved leaves, no drafts, ready, analysis running, zero affected sessions, ranked candidates, and load failure (not confused with zero rows).

## 9. Affected-session / ranking verification

Offline fixture `SubstitutionSimulationFixtureTest`: leave intersects synthetic Friday session → one affected session → ranked eligible substitute + truthful rejection reasons. No DB writes.

## 10. Simulation write safety

Simulation banner retained; Suggest/Accept/Reject/Cancel disabled when `simulationOnly`. No persistence methods invoked in simulation path.

## 11. Files

**Created:** `SubstitutionCatalogSupport.java`, tests, this report.
**Modified:** `SubstitutionManagementPanel.java`, `AcademicModuleFactory.java`, Phase 6 docs / `PROJECT_STATUS.md` / `CHANGELOG.md`.

## 12. Offline verification

`mvn clean verify` (2026-12-04):

- Tests run: **259**
- Failures: **0**
- Errors: **0**
- Skipped: **0**
- Duration: **~35.3 s**
- Exit code: **0** (BUILD SUCCESS)

`git --no-pager diff --check`: exit **0**

## 13. Leave ID 11 acknowledgment

Operator screenshot shows leave **ID 11** as **APPROVED** (previously observed PENDING). This remediation **does not** reverse, modify, or normalize that row. Baseline fingerprint identity is **not** re-asserted without operator managed-IT verification. Treat as a potential operator-created status change requiring separate reconciliation.

## 14. Remaining limitations

- Live DB GUI acceptance still required.
- Historical leaves may legitimately yield zero affected sessions against current drafts (weekday/date mismatch).
- Operational substitution still requires ACTIVE timetable.
- No Phase 6 commit in this handoff.

## 15. Manual GUI acceptance procedure

1. Ensure Connected status; select working term on Dashboard (refresh if needed).
2. Open **Leaves** — confirm approved rows visible (do not alter ID 11).
3. Open **Substitutions** — approved leave dropdown populated; date auto-filled; draft list shows saved drafts (not only placeholder).
4. Confirm status line Ready; Analyze enabled only with complete selection.
5. Select Simulation (draft) + a draft → Analyze impact.
6. If sessions appear: select row → ranked substitutes / rejection reasons.
7. Confirm Suggest/Accept/Reject/Cancel remain disabled in simulation.
8. Click **Refresh data** after approving a leave elsewhere — new approved leave appears.
9. Narrow window: buttons fully visible; tables stay compact when empty.
