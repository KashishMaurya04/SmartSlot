# Phase 4 — Acceptance Checklist

**Status:** **ACCEPTED** by operator (2026-12-03)  
**Baseline:** 688 / users=1 · 16 tables · ADR-025 preserved  
**Proposed commit (not yet executed):** `feat: implement academic data management and scheduling configuration modules`

## Automated

- [x] `mvn clean verify` offline green (**135** Surefire after workspace-init fix)
- [x] Two consecutive `mvn -Pdb-it clean verify` (operator, 2026-12-03):
  - 13:27:12 IST — 20.487 s — Surefire **135** + Failsafe **35** = **170/170**
  - 13:35:06 IST — 29.082 s — Surefire **135** + Failsafe **35** = **170/170**
  - Failures / Errors / Skipped: **0**
- [x] Both subsequent read-only JDBC smoke probes: `SMOKE_OK` (688/688, users=1, health.ok=true)
- [x] No leaked fixtures; administrator preserved; timetables / entries / substitutions / solver runs = 0
- [x] Managed mode requires explicit dual properties (offline selection tests)
- [x] Availability dynamic grid mapping covered offline (`AvailabilityGridSupportTest`)
- [x] Workspace init regression: `WorkspaceInitializationEdtTest` (2 tests) — reproduces blueprint/`JTable` NPE; empty JDBC doubles exercise real EDT construction without concealing production failures

## Manual GUI (operator — all 15 confirmed pass, 2026-12-03)

- [x] Login as administrator (centered constrained form); Connected to `smartslot_db`
- [x] Correct password opens complete workspace (no “workspace could not be opened”)
- [x] Wrong-password / auth messaging remains usable (prior auth remediation retained)
- [x] Each Phase 4 route opens a functional page (not placeholder)
- [x] Tables load live records; department/faculty/subject labels are human-readable
- [x] Search/filter works on at least one master-data page; action bar always reachable
- [x] Add/Edit dialogs open; required-field validation visible
- [x] Unsafe deactivation blocked with understandable message (validation-only)
- [x] Availability shows teaching periods with time headers; discard / unsaved guard works
- [x] CLOSED-term availability is read-only
- [x] Teaching requirements show Flexible faculty option
- [x] Weekly demand / dashboard refresh path verified under operator checklist
- [x] Logout clears session; resize remains usable at 1366×768+
- [x] Window close / GUI shutdown confirmed by operator (see lifecycle note in closure report)
- [x] Retry after failed workspace open no longer applicable after fix; re-login after logout works

## Formal acceptance

**Phase 4 formally accepted 2026-12-03** after operator live IT ×2, smoke ×2, and full manual GUI checklist.  
Await operator authorization for the Phase 4 Git commit. **Do not begin Phase 5 until separately authorized.**
