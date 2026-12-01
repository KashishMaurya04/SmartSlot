# Phase 3 — Implementation Report

**Date:** 2026-12-01 (implementation); closed 2026-12-02
**Scope:** Stages 3A–3H (Authentication, Dashboard, Professional UI)
**Status:** **Formally accepted** for automated/live gates and dashboard shell (see `PHASE_3_FINAL_ACCEPTANCE_REPORT.md`). Remaining login/session checklist items pending explicit operator confirmation.

## Architecture

```text
Swing UI → Controller → Service → DAO → JDBC/TransactionManager → MySQL
```

Composition root: `com.smartslot.app.ApplicationContext`
Lifecycle: `DesktopApplicationController` (EDT + SwingWorker)

## Authentication

- Algorithm: PBKDF2-HMAC-SHA256
- Format: `pbkdf2-sha256$1$<iterations>$<saltB64>$<keyB64>`
- Default iterations: **600,000** (tests use 10,000)
- Salt: 16 bytes; key: 32 bytes; constant-time compare
- Generic invalid-credentials messaging; process-local login throttle
- Session: `SessionManager` holds `AuthenticatedUser` only (no password hash)

## Administrator bootstrap

- Entry: `com.smartslot.tools.AdminBootstrap`
- First-account only; advisory lock; explicit YES/confirm; no CLI passwords
- Operator-authorized bootstrap completed earlier (admin id=62). **Do not re-run.**

## UI

- FlatLaf + `UiTheme` palette
- `LoginFrame` split branding / credentials
- `MainShellFrame` sidebar + CardLayout placeholders for Phase 4/5 modules
- `DashboardPanel` KPIs, term overview, weekly demand chart + table, quick actions

## Dashboard metrics

Loaded from MySQL (not hardcoded): active faculty/subjects/batches/rooms/departments, teaching slots, qualifications, availability, timetables, leaves, selected-term requirements, weekly demand `SUM(sessions_per_week × periods_per_session)` by batch.

## ADR-025

Unchanged: composite FK retained; `TimetableParentConsistency` retained.

## Administrator bootstrap (operator)

- Successful first admin create authorized by operator
- ID 62 · username `admin` · display name SmartSlot Administrator
- Post-bootstrap smoke passed; baseline **688** / users=1

## UI/UX refinement (2026-12-02)

Corrected truncated header/quick-action labels (content-aware button sizing), compact 2×4 KPI dashboard, improved weekly-demand chart/table, sidebar hover/spacing, friendly DB status with diagnostic tooltip, responsive shell sizing for 1366×768+.

## Verification

Integration safety baseline updated to post-bootstrap **688 / users=1** without deleting the administrator. See acceptance checklist and PROJECT_STATUS.

## Integration baseline assertion correction (2026-12-02)

Operator `mvn -Pdb-it verify` reported 2 Failsafe failures with unit tests green:

| Test | Stale assertion | Actual DB |
|---|---|---|
| `BaselinePreservationIT.allSixteenTableCounts_matchAcceptedBaseline` | hardcoded total **687** | **688** |
| `DatabaseSafetyGuardIT.schema_hasExactlySixteenTablesMatchingBaseline` | hardcoded total **687** | **688** |

Root cause: `IntegrationDbSupport.EXPECTED_BASELINE` already expected users=1 (688), but two IT classes still asserted the historical Phase 2 total 687.

Corrective action (narrow):

- Centralized `PHASE2_PRE_BOOTSTRAP_BASELINE` (687/users=0) and `PHASE3_POST_BOOTSTRAP_BASELINE` (688/users=1)
- Live Failsafe continues to require Phase 3 post-bootstrap + legitimate ACTIVE ADMIN (no admin id hardcoding; no admin deletion)
- Both failing tests now assert `EXPECTED_TOTAL_RECORDS` (688)
- Offline `AcceptedBaselineDefinitionTest` covers supported totals, rejection of unexpected users/academic/operational drift, and IT username leak pattern

Live re-verification completed by operator on 2026-12-02: two consecutive `mvn -Pdb-it verify` runs (121/121) and `phase3-admin` smoke (`SMOKE_EXIT_CODE=0`). See `PHASE_3_FINAL_ACCEPTANCE_REPORT.md`.
