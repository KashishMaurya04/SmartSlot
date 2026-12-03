# Phase 4 — Workspace Initialization Fix Report

**Date:** 2026-12-03  
**HEAD:** `61bfb76` (Phase 3; Phase 4 still uncommitted)  
**Demo target:** 7 December 2026

## 1. Exact root cause and supporting evidence

After successful administrator authentication, `DesktopApplicationController.openShell` builds Phase 4 academic modules via `AcademicModuleFactory.createAll`. Construction of `AvailabilityManagementPanel` threw before the shell could be shown.

**Root cause:** Java instance-field initialization order bug in `AvailabilityManagementPanel`.

Field declarations created `JTable` with `GridModel` *before* `blueprint` was initialized:

```text
gridModel = new GridModel();
grid = new JTable(gridModel);          // JTable ctor → getColumnCount()
blueprint = AvailabilityGridSupport.fromSlots(...);  // still null above
```

`JTable` construction synchronously calls `TableModel.getColumnCount()`. `GridModel.getColumnCount()` dereferenced `blueprint`, which was still `null`, producing:

```text
java.lang.NullPointerException: Cannot invoke
  "…AvailabilityGridSupport$GridBlueprint.columnCount()"
  because "this.this$0.blueprint" is null
at AvailabilityManagementPanel$GridModel.getColumnCount(AvailabilityManagementPanel.java:510)
at javax.swing.JTable.createDefaultColumnsFromModel(JTable.java:1354)
at javax.swing.JTable.setModel(JTable.java:3756)
at javax.swing.JTable.<init>(JTable.java:705)
at AvailabilityManagementPanel.<init>(AvailabilityManagementPanel.java:56)
at AcademicModuleFactory.createAll (module=availability)
```

**Handler that surfaces the user message:**  
`DesktopApplicationController` login SwingWorker `done()` → `openShell(...)` catch →  
`"Signed in, but the workspace could not be opened. Try again."`

This is independent of MySQL connectivity (login status correctly showed Connected) and of the 688-row baseline.

**Reproduction evidence:**  
`WorkspaceInitializationEdtTest` failed with the stack above before the fix; passed after the fix (EDT, FlatLaf, stub JDBC).

## 2. Exception class and failing source location

| Item | Value |
|---|---|
| Exception | `java.lang.NullPointerException` |
| Wrapped by factory | `IllegalStateException` — `Failed to initialize workspace module 'availability': …` |
| Wrapped by openShell | `IllegalStateException` — `Workspace initialization failed at stage 'academic-modules': …` |
| Failing method | `AvailabilityManagementPanel.GridModel.getColumnCount()` |
| Trigger line | `AvailabilityManagementPanel` field init — `new JTable(gridModel)` |
| Stage | `academic-modules` (module key `availability`) |

## 3. Files modified

| File | Change |
|---|---|
| `src/main/java/com/smartslot/ui/management/AvailabilityManagementPanel.java` | Initialize `blueprint` before `GridModel`/`JTable`; defensive null checks in `getColumnCount` / `getColumnName` |
| `src/test/java/com/smartslot/ui/management/WorkspaceInitializationEdtTest.java` | EDT regression: full `createAll` + `MainShellFrame`, and per-module construction |
| `docs/PHASE_4_WORKSPACE_INITIALIZATION_FIX_REPORT.md` | This report |
| `docs/PROJECT_STATUS.md` | Status update |
| `CHANGELOG.md` | Unreleased fix note |

Diagnostics retained from prior investigation (safe stack logging, no secrets):

- `AcademicModuleFactory.put` — per-module `log.error` + wrapping `IllegalStateException`
- `DesktopApplicationController.openShell` — staged `stage=` logging; login disposed only after shell construction; shell-open catch clears session + cancels `UiWorkers`

## 4. Explanation of the correction

`blueprint` is now declared and initialized to an empty `GridBlueprint` **before** `GridModel` and `JTable` field initializers run. `getColumnCount()` therefore always sees a non-null blueprint during construction.

Defensive null guards remain in `GridModel` so a future reorder cannot silently reintroduce the same NPE during `JTable` construction.

No authentication bypass, no module disabling, no schema/seed changes, no credential handling changes.

## 5. Regression tests added

`WorkspaceInitializationEdtTest`:

1. `academicModulesAndShell_constructOnEdt` — constructs dashboard, all 10 Phase 4 modules, and `MainShellFrame` on the EDT.
2. `eachAcademicModule_constructsIndividuallyOnEdt` — constructs each management panel alone and reports which module fails.

Both require a non-headless graphical environment (`assumeFalse(GraphicsEnvironment.isHeadless())`).

## 6. Actual build and test results

```text
mvn clean verify
Tests run: 135, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

(Previous offline baseline was 133 Surefire tests; +2 from this suite.)

`mvn -Pdb-it verify`: **not run in this agent session** — `SMARTSLOT_DB_*` credentials were not available in the agent environment.

## 7. Database baseline verification

No migrations, seeds, provisioning, privilege, or schema changes were made. Accepted baseline remains **688** records / **1** administrator by design.

Read-only JDBC smoke probe: **not re-run here** (credentials absent in agent env). Operator should re-run before demo if desired:

```powershell
mvn -q exec:java "-Dexec.mainClass=com.smartslot.tools.ReadOnlyJdbcSmokeProbe"
```

## 8. Remaining manual verification requirements

1. Launch: `mvn -q exec:java` or `java -jar target/smartslot-0.1.0-SNAPSHOT.jar`
2. Confirm login status shows Connected to `smartslot_db`
3. Sign in as administrator → workspace/dashboard must open (no “workspace could not be opened”)
4. Open **Availability** — matrix loads; logout → login again works
5. Optional: `mvn -Pdb-it verify` with local credentials; smoke probe before/after

## 9. Phase 4 acceptance recommendation

**Blocker closed.** Operator formal acceptance recorded 2026-12-03 (live 170/170 ×2, smoke 688 ×2, full GUI checklist). See `PHASE_4_FINAL_CLOSURE_REPORT.md`. Commit still awaits operator authorization; Phase 5 not started.
